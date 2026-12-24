package com.ainexus.nexusgateway.entity;

import jakarta.persistence.*;
import java.util.UUID;

/** One row of the api_key table. Only the hash of a key is stored, never the key itself. */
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
