package com.ainexus.nexusgateway.runtime;

public record ExecuteResult(String output, String provider, String model,
                            int promptVersion, boolean truncated,
                            int inputTokens, int outputTokens, long latencyMs) {}