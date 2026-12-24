package com.ainexus.nexusgateway.provider;

public record AiRequest(String model, String prompt, int maxTokens) {}