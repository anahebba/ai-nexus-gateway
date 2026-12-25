package com.ainexus.nexusgateway.entity;

import com.ainexus.nexusgateway.dto.AiCallEvent;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * One row of the execution_log table: the record of one call.
 * It is created when the call starts, and filled in as the call goes on.
 */
@Entity
@Table(name = "execution_log")
public class ExecutionLog {
    // Made once per call. The Kafka event carries the same id, so a repeated event cannot add a second row
    @Id private UUID id;
    private UUID applicationId;
    private String useCaseKey;
    private Integer promptVersion;
    private String provider;
    private String model;
    private Integer inputTokens;
    private Integer outputTokens;
    private BigDecimal costUsd;
    private Long latencyMs;
    private String status;
    private String errorMessage;
    private Instant createdAt = Instant.now();

    protected ExecutionLog() {}

    // 1. The key was accepted: we know the app and the use case
    public ExecutionLog(UUID applicationId, String useCaseKey) {
        this.id = UUID.randomUUID();
        this.applicationId = applicationId;
        this.useCaseKey = useCaseKey;
    }

    // The same call, made again from its Kafka event
    public ExecutionLog(AiCallEvent event) {
        this.id = event.eventId();
        this.applicationId = event.applicationId();
        this.useCaseKey = event.useCaseKey();
        this.promptVersion = event.promptVersion();
        this.provider = event.provider();
        this.model = event.model();
        this.inputTokens = event.inputTokens();
        this.outputTokens = event.outputTokens();
        this.costUsd = event.costUsd();
        this.latencyMs = event.latencyMs();
        this.status = event.status();
        this.errorMessage = event.errorMessage();
        this.createdAt = event.createdAt();
    }

    // 2. The setup was found
    public void setup(int promptVersion, String provider, String model) {
        this.promptVersion = promptVersion;
        this.provider = provider;
        this.model = model;
    }

    // 3a. The AI answered
    public void success(int inputTokens, int outputTokens, BigDecimal costUsd, long latencyMs) {
        this.status = "SUCCESS";
        this.inputTokens = inputTokens;
        this.outputTokens = outputTokens;
        this.costUsd = costUsd;
        this.latencyMs = latencyMs;
    }

    // 3b. Something went wrong: REJECTED is the caller's mistake, FAILED is our side or the AI
    public void failure(String status, String errorMessage) {
        this.status = status;
        this.errorMessage = errorMessage;
    }

    public UUID getId() { return id; }
    public UUID getApplicationId() { return applicationId; }
    public Instant getCreatedAt() { return createdAt; }
    public String getUseCaseKey() { return useCaseKey; }
    public String getProvider() { return provider; }
    public String getModel() { return model; }
    public Integer getPromptVersion() { return promptVersion; }
    public Integer getInputTokens() { return inputTokens; }
    public Integer getOutputTokens() { return outputTokens; }
    public Long getLatencyMs() { return latencyMs; }
    public String getStatus() { return status; }
    public String getErrorMessage() { return errorMessage; }
    public BigDecimal getCostUsd() { return costUsd; }
}
