package com.ainexus.nexusgateway.entity;

import jakarta.persistence.*;
import java.util.UUID;

/** One row of the console_user table: a person who may log in to the console. */
@Entity
@Table(name = "console_user")
public class ConsoleUser {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private String email;
    private String passwordHash;
    private String role;
    @Column(name = "is_active")
    private boolean active = true;

    protected ConsoleUser() {}

    public ConsoleUser(String email, String passwordHash, String role) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
    }

    public void switchOff() { active = false; }
    public void switchOn() { active = true; }
    public void changePassword(String newHash) { passwordHash = newHash; }

    public UUID getId() { return id; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public String getRole() { return role; }
    public boolean isAdmin() { return "ADMIN".equals(role); }
    public boolean isAuditor() { return "AUDITOR".equals(role); }
    // Viewers and auditors only look
    public boolean isReader() { return isAuditor() || "VIEWER".equals(role); }
    public boolean isActive() { return active; }
}
