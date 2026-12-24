package com.ainexus.nexusgateway.provider;

public record AiResponse(String provider, String model, String text,
                         StopReason stopReason, int inputTokens,
                         int outputTokens, long latencyMs) {}