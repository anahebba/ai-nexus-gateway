package com.ainexus.nexusgateway.service;

import com.ainexus.nexusgateway.dto.AiAnswer;
import com.ainexus.nexusgateway.dto.BudgetReservation;
import com.ainexus.nexusgateway.dto.ExecuteResult;
import com.ainexus.nexusgateway.dto.UseCaseSetup;
import com.ainexus.nexusgateway.entity.Application;
import com.ainexus.nexusgateway.entity.ExecutionLog;
import com.ainexus.nexusgateway.exception.NexusException;
import com.ainexus.nexusgateway.provider.AiResponse;
import com.ainexus.nexusgateway.provider.StopReason;
import java.math.BigDecimal;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * Runs one AI call from start to finish. It calls each helper in the right order:
 * 1. check the key          ApiKeyService
 * 2. check the rate limit   RateLimiter
 * 3. find the setup         UseCaseSetupService
 * 4. fill in the prompt     PromptRenderer
 * 5. seen this before?      SavedAnswerService
 * 6. hold the money         MonthlyBudgetService
 * 7. ask the AI             AiProviderCaller, which also knows the backup
 * 8. pay the real cost      CostCalculator and MonthlyBudgetService
 * 9. keep the answer        SavedAnswerService
 * 10. tell Kafka            AiCallEventSender, and a reader saves the log later
 */
@Service
public class ExecutionService {

    private final ApiKeyService apiKeys;
    private final RateLimiter rateLimiter;
    private final UseCaseSetupService useCaseSetups;
    private final PromptRenderer renderer;
    private final SavedAnswerService savedAnswers;
    private final AiProviderCaller aiProvider;
    private final CostCalculator costs;
    private final MonthlyBudgetService budgets;
    private final AiCallEventSender events;

    public ExecutionService(ApiKeyService apiKeys, RateLimiter rateLimiter,
                            UseCaseSetupService useCaseSetups, PromptRenderer renderer,
                            SavedAnswerService savedAnswers,
                            AiProviderCaller aiProvider, CostCalculator costs,
                            MonthlyBudgetService budgets, AiCallEventSender events) {
        this.apiKeys = apiKeys;
        this.rateLimiter = rateLimiter;
        this.useCaseSetups = useCaseSetups;
        this.renderer = renderer;
        this.savedAnswers = savedAnswers;
        this.aiProvider = aiProvider;
        this.costs = costs;
        this.budgets = budgets;
        this.events = events;
    }

    public ExecuteResult execute(String rawKey, String useCaseKey, Map<String, String> inputs) {
        // Outside the try: a wrong key belongs to no app, so there is nothing to log it against
        Application app = apiKeys.authenticate(rawKey);
        ExecutionLog entry = new ExecutionLog(app.getId(), useCaseKey);
        try {
            return run(app, useCaseKey, inputs, entry);
        } catch (NexusException e) {
            // An error we expect. Below 500 is the caller's mistake, 500 and above is our side or the AI
            entry.failure(e.getStatus() >= 500 ? "FAILED" : "REJECTED", e.getMessage());
            throw e;
        } catch (RuntimeException e) {
            // An error we did not expect, such as a bug
            entry.failure("FAILED", e.toString());
            throw e;
        } finally {
            // Runs after success and after failure, so every call is recorded
            events.send(entry);
        }
    }

    private ExecuteResult run(Application app, String useCaseKey,
                              Map<String, String> inputs, ExecutionLog entry) {
        // 2. Too many calls? Stop here, before anything costs money
        rateLimiter.stopIfTooManyCalls(app.getId());

        // 3. Which prompt, provider, model and limit? From Redis, or from Postgres if there is no copy
        UseCaseSetup setup = useCaseSetups.find(app.getId(), useCaseKey);
        entry.setup(setup.promptVersion(), setup.provider(), setup.model());

        // 4. Put the inputs into the prompt
        String userPrompt = renderer.render(setup.userPrompt(), inputs);

        // 5. The same question as before? Give the saved answer, which costs nothing
        String savedAnswerKey = savedAnswers.redisKeyFor(app.getId(), setup, userPrompt);
        String savedAnswer = savedAnswers.find(savedAnswerKey);
        if (savedAnswer != null) {
            entry.success(0, 0, BigDecimal.ZERO, 0);
            return new ExecuteResult(savedAnswer, setup.provider(), setup.model(),
                    setup.promptVersion(), false, 0, 0, BigDecimal.ZERO, 0);
        }

        // 6. Hold the most this call can cost, or stop here when the budget is used up
        BudgetReservation reservation = budgets.reserve(app, costs.calculateHighest(setup, userPrompt));

        // 7. The slow part, and the part that costs money
        AiAnswer answer;
        try {
            answer = aiProvider.ask(setup, userPrompt);
        } catch (RuntimeException e) {
            budgets.giveBack(reservation);
            throw e;
        }

        AiResponse response = answer.response();
        entry.setup(setup.promptVersion(), answer.provider(), answer.model());

        // 8. Now we know the real cost
        BigDecimal cost = costs.calculate(answer.provider(), answer.model(),
                response.inputTokens(), response.outputTokens());
        budgets.replaceWithRealCost(reservation, cost);
        entry.success(response.inputTokens(), response.outputTokens(), cost, response.latencyMs());

        // 9. Keep the answer for next time, but only a complete one from the main AI
        if (response.stopReason() == StopReason.COMPLETED && !answer.fromBackup()) {
            savedAnswers.save(savedAnswerKey, response.text());
        }

        // MAX_TOKENS means the answer hit the limit and may be cut off
        return new ExecuteResult(response.text(), response.provider(), response.model(),
                setup.promptVersion(), response.stopReason() == StopReason.MAX_TOKENS,
                response.inputTokens(), response.outputTokens(), cost, response.latencyMs());
    }
}
