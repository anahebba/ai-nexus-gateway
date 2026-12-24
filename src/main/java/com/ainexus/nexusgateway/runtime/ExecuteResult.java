package com.ainexus.nexusgateway.runtime;

import java.math.BigDecimal;

public record ExecuteResult(String output, String provider, String model,
                            int promptVersion, boolean truncated,
                            int inputTokens, int outputTokens,
                            BigDecimal costUsd, long latencyMs) {}