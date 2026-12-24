package com.ainexus.nexusgateway.dto;

import java.math.BigDecimal;

/**
 * What the caller gets back after an AI call.
 * truncated = true means the answer hit the token limit and may be cut off.
 * costUsd is null when we have no price for the model.
 */
public record ExecuteResult(String output, String provider, String model,
                            int promptVersion, boolean truncated,
                            int inputTokens, int outputTokens,
                            BigDecimal costUsd, long latencyMs) {}
