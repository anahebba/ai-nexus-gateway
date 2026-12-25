package com.ainexus.nexusgateway.entity;

import jakarta.persistence.*;
import java.util.UUID;

/**
 * One complete setup for a use case: which prompt, provider, model and token limit.
 * A use case can have many setups, but the database allows only one active setup.
 */
@Entity
@Table(name = "use_case_config")
public class UseCaseConfig {
    @Id private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "use_case_id")
    private UseCase useCase;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "prompt_version_id")
    private PromptVersion promptVersion;

    private String provider;
    private String model;
    // Asked when the main provider fails. Null means there is no backup
    private String backupProvider;
    private String backupModel;
    // The most tokens the AI may write in its answer
    private Integer maxTokens;

    // The column is called is_active and the field active, so we connect them ourselves
    @Column(name = "is_active")
    private boolean active;

    protected UseCaseConfig() {}

    public PromptVersion getPromptVersion() { return promptVersion; }
    public String getProvider() { return provider; }
    public String getModel() { return model; }
    public String getBackupProvider() { return backupProvider; }
    public String getBackupModel() { return backupModel; }
    public Integer getMaxTokens() { return maxTokens; }
}
