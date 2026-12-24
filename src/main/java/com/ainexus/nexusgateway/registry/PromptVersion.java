package com.ainexus.nexusgateway.registry;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "prompt_version")
public class PromptVersion {
    @Id private UUID id;
    private Integer version;
    private String systemTemplate;
    private String userTemplate;

    protected PromptVersion() {}

    public Integer getVersion() { return version; }
    public String getSystemTemplate() { return systemTemplate; }
    public String getUserTemplate() { return userTemplate; }
}