package com.ainexus.nexusgateway.provider;

/** An answer in our own format, the same for every provider. */
public record AiResponse(String provider, String model, String text,
                         StopReason stopReason, int inputTokens,
                         int outputTokens, long latencyMs) {}
