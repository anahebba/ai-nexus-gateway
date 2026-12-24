package com.ainexus.nexusgateway.provider.ollama;

import com.fasterxml.jackson.annotation.JsonProperty;

public record OllamaResponse(
        String model,
        OllamaRequest.Message message,
        @JsonProperty("done_reason") String doneReason,
        @JsonProperty("prompt_eval_count") Integer inputTokens,
        @JsonProperty("eval_count") Integer outputTokens
) {}