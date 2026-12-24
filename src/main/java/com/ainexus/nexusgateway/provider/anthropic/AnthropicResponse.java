package com.ainexus.nexusgateway.provider.anthropic;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/** The JSON that Claude sends back. */
public record AnthropicResponse(
        String model,
        List<ContentBlock> content,
        @JsonProperty("stop_reason") String stopReason,
        Usage usage
) {}
