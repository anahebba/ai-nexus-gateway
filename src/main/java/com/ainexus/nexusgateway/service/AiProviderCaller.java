package com.ainexus.nexusgateway.service;

import com.ainexus.nexusgateway.dto.UseCaseSetup;
import com.ainexus.nexusgateway.exception.NexusException;
import com.ainexus.nexusgateway.provider.AiRequest;
import com.ainexus.nexusgateway.provider.AiResponse;
import com.ainexus.nexusgateway.provider.ProviderAdapter;
import com.ainexus.nexusgateway.provider.ProviderRegistry;
import java.net.http.HttpTimeoutException;
import java.util.concurrent.ThreadLocalRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/** Asks the AI provider, and tries again when the problem may pass by itself. */
@Service
public class AiProviderCaller {

    private static final Logger log = LoggerFactory.getLogger(AiProviderCaller.class);
    private static final int MAX_TRIES = 3;

    private final ProviderRegistry providers;
    private final long firstWaitMillis;

    public AiProviderCaller(ProviderRegistry providers,
                            @Value("${nexus.provider.first-wait-millis}") long firstWaitMillis) {
        this.providers = providers;
        this.firstWaitMillis = firstWaitMillis;
    }

    public AiResponse ask(UseCaseSetup setup, String userPrompt) {
        ProviderAdapter provider = providers.get(setup.provider());
        AiRequest request = new AiRequest(
                setup.model(), setup.systemPrompt(), userPrompt, setup.maxTokens());

        int tryNumber = 1;
        while (true) {
            try {
                return provider.call(request);
            } catch (RestClientException e) {
                if (tryNumber == MAX_TRIES || !mayWorkNextTime(e)) {
                    throw toClearError(e);
                }
                log.warn("Try {} of {} with {} failed: {}",
                        tryNumber, MAX_TRIES, setup.provider(), reason(e));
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

    // Our own message, because the provider's error could show private details
    private NexusException toClearError(RestClientException e) {
        log.warn("The AI provider failed: {}", reason(e));
        return isTimeout(e)
                ? new NexusException(504, "PROVIDER_TIMEOUT", "The AI provider took too long")
                : new NexusException(502, "PROVIDER_ERROR", "The AI provider returned an error");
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
