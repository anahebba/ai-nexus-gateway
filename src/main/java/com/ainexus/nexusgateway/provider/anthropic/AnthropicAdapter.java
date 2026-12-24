package com.ainexus.nexusgateway.provider.anthropic;

import com.ainexus.nexusgateway.provider.*;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Translates between our own format and the format of Claude. */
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

        // Claude can also send thinking blocks, so keep only the text
        String text = response.content().stream()
                .filter(block -> "text".equals(block.type()))
                .map(ContentBlock::text)
                .collect(Collectors.joining());

        return new AiResponse(name(), response.model(), text,
                toStopReason(response.stopReason()),
                response.usage().inputTokens(),
                response.usage().outputTokens(), latencyMs);
    }

    // Claude's words -> our words. An empty or unknown reason becomes OTHER
    private StopReason toStopReason(String reason) {
        return switch (reason) {
            case "end_turn" -> StopReason.COMPLETED;
            case "max_tokens" -> StopReason.MAX_TOKENS;
            case null, default -> StopReason.OTHER;
        };
    }
}
