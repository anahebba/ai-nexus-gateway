package com.ainexus.nexusgateway.provider.ollama;

import com.ainexus.nexusgateway.provider.*;
import java.util.List;
import org.springframework.stereotype.Component;
import java.util.ArrayList;
/** Translates between our own format and the format of Ollama. */
@Component
public class OllamaAdapter implements ProviderAdapter {

    private final OllamaClient client;

    public OllamaAdapter(OllamaClient client) {
        this.client = client;
    }

    @Override
    public String name() { return "OLLAMA"; }

    @Override
    public AiResponse call(AiRequest request) {
        long start = System.nanoTime();
        // Ollama takes the system prompt as the first message
        List<OllamaRequest.Message> messages = new ArrayList<>();
        if (request.systemPrompt() != null) {
            messages.add(new OllamaRequest.Message("system", request.systemPrompt()));
        }
        messages.add(new OllamaRequest.Message("user", request.prompt()));

        // false = send the whole answer at once, not word by word
        OllamaResponse response = client.send(new OllamaRequest(
                request.model(), messages, false,
                new OllamaRequest.Options(request.maxTokens())));
        long latencyMs = (System.nanoTime() - start) / 1_000_000;

        return new AiResponse(name(), response.model(),
                response.message().content(),
                toStopReason(response.doneReason()),
                orZero(response.inputTokens()),
                orZero(response.outputTokens()), latencyMs);
    }

    // Ollama's words -> our words
    private StopReason toStopReason(String reason) {
        return switch (reason) {
            case "stop" -> StopReason.COMPLETED;
            case "length" -> StopReason.MAX_TOKENS;
            case null, default -> StopReason.OTHER;
        };
    }

    // Ollama can leave out a token count, so use 0
    private int orZero(Integer value) {
        return value == null ? 0 : value;
    }
}
