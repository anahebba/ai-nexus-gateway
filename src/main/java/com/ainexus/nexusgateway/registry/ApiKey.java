package com.ainexus.nexusgateway.registry;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "api_key")
public class ApiKey {
    @Id private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "application_id")
    private Application application;

    private String keyHash;
    private String status;

    protected ApiKey() {}

    public Application getApplication() { return application; }
}