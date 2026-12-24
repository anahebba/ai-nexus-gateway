package com.ainexus.nexusgateway.registry;

import jakarta.persistence.*;
import java.util.UUID;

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
    private Integer maxTokens;

    @Column(name = "is_active")
    private boolean active;

    protected UseCaseConfig() {}

    public PromptVersion getPromptVersion() { return promptVersion; }
    public String getProvider() { return provider; }
    public String getModel() { return model; }
    public Integer getMaxTokens() { return maxTokens; }
}