package com.ainexus.nexusgateway.runtime;

import com.ainexus.nexusgateway.provider.*;
import com.ainexus.nexusgateway.registry.*;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class ExecutionService {

    private final ApiKeyService apiKeys;
    private final UseCaseConfigRepository configs;
    private final PromptRenderer renderer;
    private final ProviderRegistry providers;

    public ExecutionService(ApiKeyService apiKeys, UseCaseConfigRepository configs,
                            PromptRenderer renderer, ProviderRegistry providers) {
        this.apiKeys = apiKeys;
        this.configs = configs;
        this.renderer = renderer;
        this.providers = providers;
    }

    public ExecuteResult execute(String rawKey, String useCaseKey, Map<String, String> inputs) {
        Application app = apiKeys.authenticate(rawKey);

        UseCaseConfig config = configs.findActive(app.getId(), useCaseKey)
                .orElseThrow(() -> new NexusException(404, "USE_CASE_NOT_FOUND",
                        "No active setup for use case: " + useCaseKey));

        PromptVersion prompt = config.getPromptVersion();
        String userPrompt = renderer.render(prompt.getUserTemplate(), inputs);

        AiResponse response = providers.get(config.getProvider()).call(new AiRequest(
                config.getModel(), prompt.getSystemTemplate(),
                userPrompt, config.getMaxTokens()));

        return new ExecuteResult(response.text(), response.provider(), response.model(),
                prompt.getVersion(), response.stopReason() == StopReason.MAX_TOKENS,
                response.inputTokens(), response.outputTokens(), response.latencyMs());
    }
}