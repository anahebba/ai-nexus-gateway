package com.ainexus.nexusgateway.registry;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "use_case")
public class UseCase {
    @Id private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "application_id")
    private Application application;

    private String useCaseKey;

    protected UseCase() {}

    public UUID getId() { return id; }
    public String getUseCaseKey() { return useCaseKey; }
}