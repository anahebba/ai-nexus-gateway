package com.ainexus.nexusgateway.dto;

/** One prompt version of one AI job, with the model it uses. Shown on the prompts page. */
public record PromptSetup(String useCase, String description, int version, boolean active,
                          String systemPrompt, String userPrompt, String provider, String model,
                          int maxTokens, String backupProvider, String backupModel) {}
