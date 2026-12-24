package com.ainexus.nexusgateway.provider;

/** A question in our own format, the same for every provider. */
public record AiRequest(String model, String systemPrompt, String prompt, int maxTokens) {}
