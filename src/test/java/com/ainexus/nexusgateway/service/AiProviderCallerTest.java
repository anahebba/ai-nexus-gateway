package com.ainexus.nexusgateway.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ainexus.nexusgateway.dto.AiAnswer;
import com.ainexus.nexusgateway.dto.UseCaseSetup;
import com.ainexus.nexusgateway.provider.AiRequest;
import com.ainexus.nexusgateway.provider.AiResponse;
import com.ainexus.nexusgateway.provider.ProviderAdapter;
import com.ainexus.nexusgateway.provider.ProviderRegistry;
import com.ainexus.nexusgateway.provider.StopReason;
import com.ainexus.nexusgateway.service.ProviderCircuitBreaker.Decision;
import java.io.IOException;
import java.net.http.HttpTimeoutException;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/** Tests when we try again and when we give up, with a pretend provider and no waiting. */
class AiProviderCallerTest {

    private static final UseCaseSetup SETUP =
            new UseCaseSetup("FAKE", "fake-model", 200, 1, "Be brief.", "", null, null);

    private static final UseCaseSetup WITH_BACKUP = new UseCaseSetup(
            "FAKE", "fake-model", 200, 1, "Be brief.", "", "BACKUP", "backup-model");

    private boolean backupWorks = true;
    private final Queue<RestClientException> failures = new ArrayDeque<>();
    private int calls = 0;
    private final ProviderCircuitBreaker circuitBreaker = mock(ProviderCircuitBreaker.class);
    private final AiProviderCaller caller = new AiProviderCaller(
            new ProviderRegistry(List.of(new PretendProvider(), new PretendBackup())), circuitBreaker, 0);

    @Test
    void triesAgainWhenTheProviderIsBusy() {
        failures.add(status(529));
        failures.add(status(429));

        assertThat(caller.ask(SETUP, "Hello").response().text()).isEqualTo("An answer");
        assertThat(calls).isEqualTo(3);
    }

    @Test
    void triesAgainWhenTheConnectionBreaks() {
        failures.add(new ResourceAccessException("broken", new IOException("connection reset")));

        assertThat(caller.ask(SETUP, "Hello").response().text()).isEqualTo("An answer");
        assertThat(calls).isEqualTo(2);
    }

    @Test
    void givesUpAfterThreeTries() {
        failures.addAll(List.of(status(529), status(529), status(529), status(529)));

        assertThatThrownBy(() -> caller.ask(SETUP, "Hello"))
                .hasMessage("The AI provider returned an error");
        assertThat(calls).isEqualTo(3);
    }

    @Test
    void doesNotTryAgainWithAWrongKey() {
        failures.add(status(401));

        assertThatThrownBy(() -> caller.ask(SETUP, "Hello"))
                .hasMessage("The AI provider returned an error");
        assertThat(calls).isEqualTo(1);
    }

    @Test
    void doesNotTryAgainAfterALongSilence() {
        failures.add(new ResourceAccessException("silent", new HttpTimeoutException("timed out")));

        assertThatThrownBy(() -> caller.ask(SETUP, "Hello"))
                .hasMessage("The AI provider took too long");
        assertThat(calls).isEqualTo(1);
    }

    @Test
    void asksTheBackupWhenTheMainOneKeepsFailing() {
        failures.addAll(List.of(status(529), status(529), status(529)));

        AiAnswer answer = caller.ask(WITH_BACKUP, "Hello");

        assertThat(answer.response().text()).isEqualTo("A backup answer");
        assertThat(answer.fromBackup()).isTrue();
        assertThat(answer.provider()).isEqualTo("BACKUP");
        assertThat(answer.model()).isEqualTo("backup-model");
    }

    @Test
    void reportsTheMainProblemWhenTheBackupFailsToo() {
        failures.add(new ResourceAccessException("silent", new HttpTimeoutException("timed out")));
        backupWorks = false;

        assertThatThrownBy(() -> caller.ask(WITH_BACKUP, "Hello"))
                .hasMessage("The AI provider took too long");
    }

    @Test
    void goesStraightToTheBackupWhenTheBreakerIsOpen() {
        when(circuitBreaker.mayAsk("FAKE")).thenReturn(Decision.DO_NOT_ASK);

        assertThat(caller.ask(WITH_BACKUP, "Hello").fromBackup()).isTrue();
        assertThat(calls).isZero();
    }

    @Test
    void saysAtOnceThatTheProviderIsDownWhenThereIsNoBackup() {
        when(circuitBreaker.mayAsk("FAKE")).thenReturn(Decision.DO_NOT_ASK);

        assertThatThrownBy(() -> caller.ask(SETUP, "Hello"))
                .hasMessage("The AI provider is down. Please try again in a minute");
        assertThat(calls).isZero();
    }

    @Test
    void aTestCallIsTriedOnlyOnce() {
        when(circuitBreaker.mayAsk("FAKE")).thenReturn(Decision.ASK_AS_TEST);
        failures.addAll(List.of(status(529), status(529), status(529)));

        assertThat(caller.ask(WITH_BACKUP, "Hello").fromBackup()).isTrue();
        assertThat(calls).isEqualTo(1);
    }

    @Test
    void countsThreeFailedTriesAsOneFailure() {
        failures.addAll(List.of(status(529), status(529), status(529)));

        caller.ask(WITH_BACKUP, "Hello");

        verify(circuitBreaker).recordFailure("FAKE");
    }

    @Test
    void aBadPromptDoesNotCountAgainstTheProvider() {
        failures.add(status(400));

        caller.ask(WITH_BACKUP, "Hello");

        verify(circuitBreaker, never()).recordFailure(anyString());
    }

    private RestClientException status(int status) {
        return new RestClientResponseException("failed", status, "", null, null, null);
    }

    private class PretendProvider implements ProviderAdapter {
        @Override
        public String name() { return "FAKE"; }

        @Override
        public AiResponse call(AiRequest request) {
            calls++;
            RestClientException failure = failures.poll();
            if (failure != null) {
                throw failure;
            }
            return new AiResponse("FAKE", request.model(), "An answer", StopReason.COMPLETED, 10, 5, 100);
        }
    }

    private class PretendBackup implements ProviderAdapter {
        @Override
        public String name() { return "BACKUP"; }

        @Override
        public AiResponse call(AiRequest request) {
            if (!backupWorks) {
                throw status(500);
            }
            return new AiResponse("BACKUP", request.model(), "A backup answer", StopReason.COMPLETED, 10, 5, 100);
        }
    }
}
