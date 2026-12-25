package com.ainexus.nexusgateway.dto;

import com.ainexus.nexusgateway.entity.ExecutionLog;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** The message sent to Kafka after every AI call. It never holds the prompt, the answer or a key. */
public record AiCallEvent(UUID eventId, UUID applicationId, String useCaseKey,
                          Integer promptVersion, String provider, String model,
                          Integer inputTokens, Integer outputTokens, BigDecimal costUsd,
                          Long latencyMs, String status, String errorMessage, Instant createdAt) {

    public static AiCallEvent from(ExecutionLog call) {
        return new AiCallEvent(UUID.randomUUID(), call.getApplicationId(), call.getUseCaseKey(),
                call.getPromptVersion(), call.getProvider(), call.getModel(),
                call.getInputTokens(), call.getOutputTokens(), call.getCostUsd(),
                call.getLatencyMs(), call.getStatus(), call.getErrorMessage(), call.getCreatedAt());
    }
}
