package com.ainexus.nexusgateway.dto;

/** Everything needed to run one use case. Small enough to keep in Redis. */
public record UseCaseSetup(String provider, String model, int maxTokens,
                           int promptVersion, String systemPrompt, String userPrompt) {}