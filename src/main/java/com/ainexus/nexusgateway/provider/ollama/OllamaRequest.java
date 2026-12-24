package com.ainexus.nexusgateway.provider.ollama;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record OllamaRequest(String model, List<Message> messages,
                            boolean stream, Options options) {

    public record Message(String role, String content) {}

    public record Options(@JsonProperty("num_predict") int maxTokens) {}
}