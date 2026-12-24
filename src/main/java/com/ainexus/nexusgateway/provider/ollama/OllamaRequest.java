package com.ainexus.nexusgateway.provider.ollama;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/** The JSON that we send to Ollama. */
public record OllamaRequest(String model, List<Message> messages,
                            boolean stream, Options options) {

    public record Message(String role, String content) {}

    // num_predict is Ollama's name for the token limit
    public record Options(@JsonProperty("num_predict") int maxTokens) {}
}
