package com.ainexus.nexusgateway.provider.anthropic;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/** The JSON that we send to Claude. Empty fields are left out. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record AnthropicRequest(
        String model,
        // Claude writes max_tokens and Java writes maxTokens. This connects them
        @JsonProperty("max_tokens") int maxTokens,
        String system,
        List<Message> messages
) {}
