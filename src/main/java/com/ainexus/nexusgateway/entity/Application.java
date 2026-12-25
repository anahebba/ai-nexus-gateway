package com.ainexus.nexusgateway.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;

/** One row of the application table: an app that may use AI Nexus, such as salary-app. */
@Entity
@Table(name = "application")
public class Application {
    @Id private UUID id;
    private String name;
    private String status;
    private BigDecimal monthlyBudgetUsd;

    protected Application() {}

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getStatus() { return status; }
    public BigDecimal getMonthlyBudgetUsd() { return monthlyBudgetUsd; }
}
