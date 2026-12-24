package com.ainexus.nexusgateway.provider.anthropic;

import com.ainexus.nexusgateway.provider.*;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class AnthropicAdapter implements ProviderAdapter {

    private final AnthropicClient client;

    public AnthropicAdapter(AnthropicClient client) {
        this.client = client;
    }

    @Override
    public String name() { return "ANTHROPIC"; }

    @Override
    public AiResponse call(AiRequest request) {
        long start = System.nanoTime();
        AnthropicResponse response = client.send(new AnthropicRequest(
                request.model(), request.maxTokens(), request.systemPrompt(),
                List.of(new Message("user", request.prompt()))));
        long latencyMs = (System.nanoTime() - start) / 1_000_000;

        String text = response.content().stream()
                .filter(block -> "text".equals(block.type()))
                .map(ContentBlock::text)
                .collect(Collectors.joining());

        return new AiResponse(name(), response.model(), text,
                toStopReason(response.stopReason()),
                response.usage().inputTokens(),
                response.usage().outputTokens(), latencyMs);
    }

    private StopReason toStopReason(String reason) {
        return switch (reason) {
            case "end_turn" -> StopReason.COMPLETED;
            case "max_tokens" -> StopReason.MAX_TOKENS;
            case null, default -> StopReason.OTHER;
        };
    }
}