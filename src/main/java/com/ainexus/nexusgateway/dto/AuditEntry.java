package com.ainexus.nexusgateway.dto;

import java.time.Instant;

/** One line on the activity page. changedBy is null for changes made with the admin key. */
public record AuditEntry(Instant happenedAt, String changedBy, String action, String application,
                         String changedItem, String oldValue, String newValue) {}
