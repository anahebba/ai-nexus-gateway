package com.ainexus.nexusgateway.entity;

import jakarta.persistence.*;
import java.util.UUID;

/** One version of a prompt. Old versions are kept, so going back is easy. */
@Entity
@Table(name = "prompt_version")
public class PromptVersion {
    @Id private UUID id;
    private Integer version;
    // How the AI should behave
    private String systemTemplate;
    // The question, with {{blanks}} that PromptRenderer fills in
    private String userTemplate;

    protected PromptVersion() {}

    public Integer getVersion() { return version; }
    public String getSystemTemplate() { return systemTemplate; }
    public String getUserTemplate() { return userTemplate; }
}
