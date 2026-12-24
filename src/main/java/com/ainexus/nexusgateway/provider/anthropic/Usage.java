package com.ainexus.nexusgateway.provider.anthropic;

import com.fasterxml.jackson.annotation.JsonProperty;

/** How many tokens the call used. We pay for both kinds. */
public record Usage(
        @JsonProperty("input_tokens") int inputTokens,
        @JsonProperty("output_tokens") int outputTokens
) {}
