package com.ainexus.nexusgateway.provider;

public record AiRequest(String model, String systemPrompt, String prompt, int maxTokens) {}