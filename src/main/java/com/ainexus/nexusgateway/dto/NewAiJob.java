package com.ainexus.nexusgateway.dto;

/** What an admin types to add an AI job. The backup can be empty. */
public record NewAiJob(String useCase, String description, String systemPrompt, String userPrompt,
                       String provider, String model, int maxTokens,
                       String backupProvider, String backupModel) {}
