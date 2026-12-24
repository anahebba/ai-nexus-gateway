package com.ainexus.nexusgateway.execution;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "execution_log")
public class ExecutionLog {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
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

    public ExecutionLog(UUID applicationId, String useCaseKey) {
        this.applicationId = applicationId;
        this.useCaseKey = useCaseKey;
    }

    public void setup(int promptVersion, String provider, String model) {
        this.promptVersion = promptVersion;
        this.provider = provider;
        this.model = model;
    }

    public void success(int inputTokens, int outputTokens, BigDecimal costUsd, long latencyMs) {
        this.status = "SUCCESS";
        this.inputTokens = inputTokens;
        this.outputTokens = outputTokens;
        this.costUsd = costUsd;
        this.latencyMs = latencyMs;
    }

    public void failure(String status, String errorMessage) {
        this.status = status;
        this.errorMessage = errorMessage;
    }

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