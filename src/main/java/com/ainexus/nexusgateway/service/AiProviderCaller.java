package com.ainexus.nexusgateway.service;

import com.ainexus.nexusgateway.dto.AiAnswer;
import com.ainexus.nexusgateway.dto.UseCaseSetup;
import com.ainexus.nexusgateway.exception.NexusException;
import com.ainexus.nexusgateway.provider.AiRequest;
import com.ainexus.nexusgateway.provider.AiResponse;
import com.ainexus.nexusgateway.provider.ProviderAdapter;
import com.ainexus.nexusgateway.provider.ProviderRegistry;
import com.ainexus.nexusgateway.service.ProviderCircuitBreaker.Decision;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Asks the main AI, tries again when the problem may pass, and then asks the backup if there is one.
 * The circuit breaker decides whether the main AI is asked at all.
 */
@Service
public class AiProviderCaller {

    private static final Logger log = LoggerFactory.getLogger(AiProviderCaller.class);
    private static final int MAX_TRIES = 3;
    // After this time there is no new try, so that the backup still has time to answer
    private static final long NO_NEW_TRY_AFTER_NANOS = Duration.ofSeconds(5).toNanos();

    private final ProviderRegistry providers;
    private final ProviderCircuitBreaker circuitBreaker;
    private final long firstWaitMillis;

    public AiProviderCaller(ProviderRegistry providers, ProviderCircuitBreaker circuitBreaker,
                            @Value("${nexus.provider.first-wait-millis}") long firstWaitMillis) {
        this.providers = providers;
        this.circuitBreaker = circuitBreaker;
        this.firstWaitMillis = firstWaitMillis;
    }

    public AiAnswer ask(UseCaseSetup setup, String userPrompt) {
        String provider = setup.provider();
        Decision decision = circuitBreaker.mayAsk(provider);
        if (decision == Decision.DO_NOT_ASK) {
            return askBackup(setup, userPrompt, new NexusException(503, "PROVIDER_DOWN",
                    "The AI provider is down. Please try again in a minute"));
        }
        // A test call is tried only once, so that this caller does not wait long
        int maxTries = decision == Decision.ASK_AS_TEST ? 1 : MAX_TRIES;
        try {
            AiResponse response = askUpTo(maxTries, provider, setup.model(), setup, userPrompt);
            circuitBreaker.recordSuccess(provider);
            return new AiAnswer(response, provider, setup.model(), false);
        } catch (RestClientException e) {
            logFinalFailure(provider, e);
            if (!isOnlyThisRequest(e)) {
                circuitBreaker.recordFailure(provider);
            }
            return askBackup(setup, userPrompt, toClearError(e));
        }
    }

    // mainProblem is what the caller hears when there is no backup, or when the backup fails too
    private AiAnswer askBackup(UseCaseSetup setup, String userPrompt, NexusException mainProblem) {
        if (setup.backupProvider() == null) {
            throw mainProblem;
        }
        try {
            AiResponse response = askUpTo(1, setup.backupProvider(), setup.backupModel(), setup, userPrompt);
            log.warn("The backup {} answered in place of {}", setup.backupProvider(), setup.provider());
            return new AiAnswer(response, setup.backupProvider(), setup.backupModel(), true);
        } catch (RestClientException e) {
            logFinalFailure(setup.backupProvider(), e);
            throw mainProblem;
        }
    }

    private AiResponse askUpTo(int maxTries, String providerName, String model,
                               UseCaseSetup setup, String userPrompt) {
        ProviderAdapter provider = providers.get(providerName);
        AiRequest request = new AiRequest(model, setup.systemPrompt(), userPrompt, setup.maxTokens());
        long start = System.nanoTime();

        int tryNumber = 1;
        while (true) {
            try {
                return provider.call(request);
            } catch (RestClientException e) {
                boolean tooLate = System.nanoTime() - start > NO_NEW_TRY_AFTER_NANOS;
                if (tryNumber == maxTries || tooLate || !mayWorkNextTime(e)) {
                    throw e;
                }
                log.warn("Try {} of {} with {} failed: {}", tryNumber, maxTries, providerName, reason(e));
                waitBeforeNextTry(tryNumber);
                tryNumber++;
            }
        }
    }

    private boolean mayWorkNextTime(RestClientException e) {
        if (isTimeout(e)) {
            return false;   // the caller has waited long enough
        }
        if (e instanceof RestClientResponseException reply) {
            int status = reply.getStatusCode().value();
            // 429 and 529 = too busy, 500 to 503 = a problem on their side, 504 = already waited long
            return status == 429 || (status >= 500 && status != 504);
        }
        return e instanceof ResourceAccessException;   // no connection
    }

    // Waits 0.5 seconds, then 1 second. The random part keeps many callers from coming back together
    private void waitBeforeNextTry(int tryNumber) {
        long millis = firstWaitMillis * (1L << (tryNumber - 1));
        long randomExtra = ThreadLocalRandom.current().nextLong(millis / 2 + 1);
        try {
            Thread.sleep(millis + randomExtra);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new NexusException(502, "PROVIDER_ERROR", "The AI call was stopped");
        }
    }

    // ERROR for problems that a person must fix, such as a wrong key. The backup must not hide them
    private void logFinalFailure(String provider, RestClientException e) {
        if (mayWorkNextTime(e) || isTimeout(e)) {
            log.warn("{} failed: {}", provider, reason(e));
        } else {
            log.error("{} refuses our calls, please check the key and the setup: {}", provider, reason(e));
        }
    }

    // Our own message, because the provider's error could show private details
    private NexusException toClearError(RestClientException e) {
        return isTimeout(e)
                ? new NexusException(504, "PROVIDER_TIMEOUT", "The AI provider took too long")
                : new NexusException(502, "PROVIDER_ERROR", "The AI provider returned an error");
    }

    // 400 and 413: this one prompt is the problem, so it says nothing about the provider
    private boolean isOnlyThisRequest(RestClientException e) {
        return e instanceof RestClientResponseException reply
                && (reply.getStatusCode().value() == 400 || reply.getStatusCode().value() == 413);
    }

    private boolean isTimeout(RestClientException e) {
        return e.getCause() instanceof HttpTimeoutException;
    }

    private String reason(RestClientException e) {
        if (e instanceof RestClientResponseException reply) {
            return "status " + reply.getStatusCode().value();
        }
        return isTimeout(e) ? "no answer in time" : "no connection";
    }
}
