package com.ainexus.nexusgateway.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ainexus.nexusgateway.dto.AiAnswer;
import com.ainexus.nexusgateway.dto.BudgetReservation;
import com.ainexus.nexusgateway.dto.ExecuteResult;
import com.ainexus.nexusgateway.dto.UseCaseSetup;
import com.ainexus.nexusgateway.entity.Application;
import com.ainexus.nexusgateway.entity.ExecutionLog;
import com.ainexus.nexusgateway.exception.NexusException;
import com.ainexus.nexusgateway.provider.AiRequest;
import com.ainexus.nexusgateway.provider.AiResponse;
import com.ainexus.nexusgateway.provider.ProviderAdapter;
import com.ainexus.nexusgateway.provider.ProviderRegistry;
import com.ainexus.nexusgateway.provider.StopReason;
import java.math.BigDecimal;
import java.net.http.HttpTimeoutException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;

/** Tests one call from start to finish, with a fake AI and without a database or Redis. */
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

    private static final BudgetReservation RESERVATION = new BudgetReservation("spent", 500);
    private static final Map<String, String> INPUTS = Map.of("headcount", "120");

    private final FakeProvider provider = new FakeProvider();
    private final ApiKeyService apiKeys = mock(ApiKeyService.class);
    private final CostCalculator costs = mock(CostCalculator.class);
    private final UseCaseSetupService useCaseSetups = mock(UseCaseSetupService.class);
    private final RateLimiter rateLimiter = mock(RateLimiter.class);
    private final SavedAnswerService savedAnswers = mock(SavedAnswerService.class);
    private final MonthlyBudgetService budgets = mock(MonthlyBudgetService.class);
    private final AiCallEventSender events = mock(AiCallEventSender.class);
    private ExecutionService service;

    @BeforeEach
    void setUp() {
        UUID appId = UUID.randomUUID();
        Application app = mock(Application.class);
        when(app.getId()).thenReturn(appId);
        when(apiKeys.authenticate("key")).thenReturn(app);

        when(useCaseSetups.find(appId, "insights")).thenReturn(new UseCaseSetup(
                "FAKE", "fake-model", 200, 1, "Be brief.", "Headcount {{headcount}}", null, null));
        when(useCaseSetups.find(appId, "unknown")).thenThrow(
                new NexusException(404, "USE_CASE_NOT_FOUND", "No active setup"));

        when(costs.calculate(anyString(), anyString(), anyInt(), anyInt()))
                .thenReturn(new BigDecimal("0.000010"));

        when(savedAnswers.redisKeyFor(any(), any(), anyString())).thenReturn("saved-key");
        when(budgets.reserve(any(), any())).thenReturn(RESERVATION);

        service = serviceWith(new AiProviderCaller(
                new ProviderRegistry(List.of(provider)), mock(ProviderCircuitBreaker.class), 0));
    }

    private ExecutionService serviceWith(AiProviderCaller aiProvider) {
        return new ExecutionService(apiKeys, rateLimiter, useCaseSetups, new PromptRenderer(),
                savedAnswers, aiProvider, costs, budgets, events);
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
    void givesASavedAnswerWithoutAskingTheAiOrUsingTheBudget() {
        when(savedAnswers.find("saved-key")).thenReturn("A saved summary");

        ExecuteResult result = service.execute("key", "insights", INPUTS);

        assertThat(result.output()).isEqualTo("A saved summary");
        assertThat(result.costUsd()).isEqualByComparingTo("0");
        assertThat(provider.lastRequest).isNull();
        verifyNoInteractions(budgets);
        assertThat(savedLog().getStatus()).isEqualTo("SUCCESS");
    }

    @Test
    void savesACompleteAnswer() {
        service.execute("key", "insights", INPUTS);

        verify(savedAnswers).save("saved-key", "A summary");
    }

    @Test
    void showsTheBackupInTheLogAndDoesNotKeepItsAnswer() {
        AiProviderCaller aiProvider = mock(AiProviderCaller.class);
        when(aiProvider.ask(any(), anyString())).thenReturn(new AiAnswer(
                new AiResponse("BACKUP", "backup-model", "A backup answer", StopReason.COMPLETED, 10, 5, 100),
                "BACKUP", "backup-model", true));

        ExecuteResult result = serviceWith(aiProvider).execute("key", "insights", INPUTS);

        assertThat(result.provider()).isEqualTo("BACKUP");
        assertThat(savedLog().getProvider()).isEqualTo("BACKUP");
        verify(savedAnswers, never()).save(anyString(), anyString());
    }

    @Test
    void replacesTheHeldMoneyWithTheRealCost() {
        service.execute("key", "insights", INPUTS);

        verify(budgets).replaceWithRealCost(RESERVATION, new BigDecimal("0.000010"));
    }

    @Test
    void givesTheHeldMoneyBackWhenTheProviderFails() {
        provider.failure = new RestClientException("down");

        failingCall("insights", INPUTS);

        verify(budgets).giveBack(RESERVATION);
    }

    @Test
    void saysWhenTheAnswerWasCutOff() {
        provider.stopReason = StopReason.MAX_TOKENS;

        assertThat(service.execute("key", "insights", INPUTS).truncated()).isTrue();
        verify(savedAnswers, never()).save(anyString(), anyString());
    }

    @Test
    void rejectsAMissingInputBeforeCallingTheProvider() {
        NexusException error = failingCall("insights", Map.of());

        assertThat(error.getStatus()).isEqualTo(400);
        assertThat(provider.lastRequest).isNull();
        assertThat(savedLog().getStatus()).isEqualTo("REJECTED");
    }

    @Test
    void refusesTooManyCallsBeforeCallingTheProvider() {
        doThrow(new NexusException(429, "TOO_MANY_REQUESTS", "Too many calls"))
                .when(rateLimiter).stopIfTooManyCalls(any());

        NexusException error = failingCall("insights", INPUTS);

        assertThat(error.getStatus()).isEqualTo(429);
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

    // Makes a call that must fail, and returns the error
    private NexusException failingCall(String useCase, Map<String, String> inputs) {
        return catchThrowableOfType(NexusException.class,
                () -> service.execute("key", useCase, inputs));
    }

    // Returns the call that was given to the sender
    private ExecutionLog savedLog() {
        ArgumentCaptor<ExecutionLog> captor = ArgumentCaptor.forClass(ExecutionLog.class);
        verify(events).send(captor.capture());
        return captor.getValue();
    }
}
