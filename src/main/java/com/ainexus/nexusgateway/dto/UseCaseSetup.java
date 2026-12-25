package com.ainexus.nexusgateway.dto;

/** Everything needed to run one use case. Small enough to keep in Redis. The backup can be null. */
public record UseCaseSetup(String provider, String model, int maxTokens,
                           int promptVersion, String systemPrompt, String userPrompt,
                           String backupProvider, String backupModel) {}
