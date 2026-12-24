package com.ainexus.nexusgateway.registry;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "application")
public class Application {
    @Id private UUID id;
    private String name;
    private String status;

    protected Application() {}

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getStatus() { return status; }
}