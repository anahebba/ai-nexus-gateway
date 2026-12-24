package com.ainexus.nexusgateway.entity;

import jakarta.persistence.*;
import java.util.UUID;

/** One AI job that an app can ask for by name, such as insights.country_pay. */
@Entity
@Table(name = "use_case")
public class UseCase {
    @Id private UUID id;

    // Each use case belongs to one app, so two apps can use the same name
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "application_id")
    private Application application;

    private String useCaseKey;

    protected UseCase() {}

    public UUID getId() { return id; }
    public String getUseCaseKey() { return useCaseKey; }
}
