package com.ainexus.nexusgateway.service;

import com.ainexus.nexusgateway.dto.ExecuteResult;
import com.ainexus.nexusgateway.entity.Application;
import com.ainexus.nexusgateway.entity.ExecutionLog;
import com.ainexus.nexusgateway.entity.PromptVersion;
import com.ainexus.nexusgateway.entity.UseCaseConfig;
import com.ainexus.nexusgateway.exception.NexusException;
import com.ainexus.nexusgateway.provider.AiRequest;
import com.ainexus.nexusgateway.provider.AiResponse;
import com.ainexus.nexusgateway.provider.ProviderRegistry;
import com.ainexus.nexusgateway.provider.StopReason;
import com.ainexus.nexusgateway.repository.UseCaseConfigRepository;
import java.math.BigDecimal;
import java.net.http.HttpTimeoutException;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

@Service
public class ExecutionService {

    private final ApiKeyService apiKeys;
    private final UseCaseConfigRepository configs;
    private final PromptRenderer renderer;
    private final ProviderRegistry providers;
    private final CostCalculator costs;
    private final ExecutionLogger logger;

    public ExecutionService(ApiKeyService apiKeys, UseCaseConfigRepository configs,
                            PromptRenderer renderer, ProviderRegistry providers,
                            CostCalculator costs, ExecutionLogger logger) {
        this.apiKeys = apiKeys;
        this.configs = configs;
        this.renderer = renderer;
        this.providers = providers;
        this.costs = costs;
        this.logger = logger;
    }

    public ExecuteResult execute(String rawKey, String useCaseKey, Map<String, String> inputs) {
        Application app = apiKeys.authenticate(rawKey);
        ExecutionLog entry = new ExecutionLog(app.getId(), useCaseKey);
        try {
            return run(app, useCaseKey, inputs, entry);
        } catch (NexusException e) {
            entry.failure(e.getStatus() >= 500 ? "FAILED" : "REJECTED", e.getMessage());
            throw e;
        } catch (RuntimeException e) {
            entry.failure("FAILED", e.toString());
            throw e;
        } finally {
            logger.save(entry);
        }
    }

    private ExecuteResult run(Application app, String useCaseKey,
                              Map<String, String> inputs, ExecutionLog entry) {
        UseCaseConfig config = configs.findActive(app.getId(), useCaseKey)
                .orElseThrow(() -> new NexusException(404, "USE_CASE_NOT_FOUND",
                        "No active setup for use case: " + useCaseKey));
        PromptVersion prompt = config.getPromptVersion();
        entry.setup(prompt.getVersion(), config.getProvider(), config.getModel());

        String userPrompt = renderer.render(prompt.getUserTemplate(), inputs);
        AiResponse response = callProvider(config, prompt, userPrompt);

        BigDecimal cost = costs.calculate(config.getProvider(), config.getModel(),
                response.inputTokens(), response.outputTokens());
        entry.success(response.inputTokens(), response.outputTokens(), cost, response.latencyMs());

        return new ExecuteResult(response.text(), response.provider(), response.model(),
                prompt.getVersion(), response.stopReason() == StopReason.MAX_TOKENS,
                response.inputTokens(), response.outputTokens(), cost, response.latencyMs());
    }

    private AiResponse callProvider(UseCaseConfig config, PromptVersion prompt, String userPrompt) {
        try {
            return providers.get(config.getProvider()).call(new AiRequest(
                    config.getModel(), prompt.getSystemTemplate(),
                    userPrompt, config.getMaxTokens()));
        } catch (RestClientException e) {
            if (e.getCause() instanceof HttpTimeoutException) {
                throw new NexusException(504, "PROVIDER_TIMEOUT", "The AI provider took too long");
            }
            throw new NexusException(502, "PROVIDER_ERROR", "The AI provider returned an error");
        }
    }
}