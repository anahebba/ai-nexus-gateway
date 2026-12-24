package com.ainexus.nexusgateway.runtime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ainexus.nexusgateway.execution.CostCalculator;
import com.ainexus.nexusgateway.execution.ExecutionLog;
import com.ainexus.nexusgateway.execution.ExecutionLogger;
import com.ainexus.nexusgateway.provider.AiRequest;
import com.ainexus.nexusgateway.provider.AiResponse;
import com.ainexus.nexusgateway.provider.ProviderAdapter;
import com.ainexus.nexusgateway.provider.ProviderRegistry;
import com.ainexus.nexusgateway.provider.StopReason;
import com.ainexus.nexusgateway.registry.ApiKeyService;
import com.ainexus.nexusgateway.registry.Application;
import com.ainexus.nexusgateway.registry.NexusException;
import com.ainexus.nexusgateway.registry.PromptVersion;
import com.ainexus.nexusgateway.registry.UseCaseConfig;
import com.ainexus.nexusgateway.registry.UseCaseConfigRepository;
import java.math.BigDecimal;
import java.net.http.HttpTimeoutException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;

class ExecutionServiceTest {

    /** Stands in for Claude, so tests are free, fast and give the same answer every time. */
    private static class FakeProvider implements ProviderAdapter {
        private StopReason stopReason = StopReason.COMPLETED;
        private RuntimeException failure;
        private AiRequest lastRequest;

        @Override
        public String name() { return "FAKE"; }

        @Override
        public AiResponse call(AiRequest request) {
            lastRequest = request;
            if (failure != null) {
                throw failure;
            }
            return new AiResponse("FAKE", request.model(), "A summary", stopReason, 10, 5, 100);
        }
    }

    private static final Map<String, String> INPUTS = Map.of("headcount", "120");

    private final FakeProvider provider = new FakeProvider();
    private final UseCaseConfigRepository configs = mock(UseCaseConfigRepository.class);
    private final ExecutionLogger logger = mock(ExecutionLogger.class);
    private ExecutionService service;

    @BeforeEach
    void setUp() {
        UUID appId = UUID.randomUUID();
        Application app = mock(Application.class);
        when(app.getId()).thenReturn(appId);
        ApiKeyService apiKeys = mock(ApiKeyService.class);
        when(apiKeys.authenticate("key")).thenReturn(app);

        PromptVersion prompt = mock(PromptVersion.class);
        when(prompt.getVersion()).thenReturn(1);
        when(prompt.getSystemTemplate()).thenReturn("Be brief.");
        when(prompt.getUserTemplate()).thenReturn("Headcount {{headcount}}");

        UseCaseConfig config = mock(UseCaseConfig.class);
        when(config.getPromptVersion()).thenReturn(prompt);
        when(config.getProvider()).thenReturn("FAKE");
        when(config.getModel()).thenReturn("fake-model");
        when(config.getMaxTokens()).thenReturn(200);
        when(configs.findActive(appId, "insights")).thenReturn(Optional.of(config));

        CostCalculator costs = mock(CostCalculator.class);
        when(costs.calculate(anyString(), anyString(), anyInt(), anyInt()))
                .thenReturn(new BigDecimal("0.000010"));

        service = new ExecutionService(apiKeys, configs, new PromptRenderer(),
                new ProviderRegistry(List.of(provider)), costs, logger);
    }

    @Test
    void returnsTheAnswerAndLogsSuccess() {
        ExecuteResult result = service.execute("key", "insights", INPUTS);

        assertThat(result.output()).isEqualTo("A summary");
        assertThat(result.promptVersion()).isEqualTo(1);
        assertThat(result.truncated()).isFalse();
        assertThat(provider.lastRequest.prompt()).isEqualTo("Headcount 120");
        assertThat(provider.lastRequest.maxTokens()).isEqualTo(200);
        assertThat(savedLog().getStatus()).isEqualTo("SUCCESS");
        assertThat(savedLog().getCostUsd()).isEqualByComparingTo("0.000010");
    }

    @Test
    void saysWhenTheAnswerWasCutOff() {
        provider.stopReason = StopReason.MAX_TOKENS;

        assertThat(service.execute("key", "insights", INPUTS).truncated()).isTrue();
    }

    @Test
    void rejectsAMissingInputBeforeCallingTheProvider() {
        NexusException error = failingCall("insights", Map.of());

        assertThat(error.getStatus()).isEqualTo(400);
        assertThat(provider.lastRequest).isNull();
        assertThat(savedLog().getStatus()).isEqualTo("REJECTED");
    }

    @Test
    void rejectsAnUnknownUseCase() {
        NexusException error = failingCall("unknown", INPUTS);

        assertThat(error.getStatus()).isEqualTo(404);
        assertThat(savedLog().getStatus()).isEqualTo("REJECTED");
    }

    @Test
    void hidesProviderDetailsFromTheCaller() {
        provider.failure = new RestClientException("secret internal detail");

        NexusException error = failingCall("insights", INPUTS);

        assertThat(error.getStatus()).isEqualTo(502);
        assertThat(error.getMessage()).doesNotContain("secret");
        assertThat(savedLog().getStatus()).isEqualTo("FAILED");
    }

    @Test
    void reportsATimeoutSeparately() {
        provider.failure = new ResourceAccessException("I/O error",
                new HttpTimeoutException("timed out"));

        assertThat(failingCall("insights", INPUTS).getStatus()).isEqualTo(504);
    }

    private NexusException failingCall(String useCase, Map<String, String> inputs) {
        return catchThrowableOfType(NexusException.class,
                () -> service.execute("key", useCase, inputs));
    }

    private ExecutionLog savedLog() {
        ArgumentCaptor<ExecutionLog> captor = ArgumentCaptor.forClass(ExecutionLog.class);
        verify(logger).save(captor.capture());
        return captor.getValue();
    }
}
