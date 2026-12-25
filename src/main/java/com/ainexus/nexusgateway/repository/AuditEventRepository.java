package com.ainexus.nexusgateway.repository;

import java.sql.Types;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Adds records of changes. There is no edit or delete here, and Postgres refuses both. */
@Repository
public class AuditEventRepository {

    private final JdbcClient database;

    public AuditEventRepository(JdbcClient database) {
        this.database = database;
    }

    /** For changes made with the admin key, where we do not know the person. */
    public void save(String action, String applicationName, String changedItem,
                     String oldValue, String newValue) {
        save(null, action, applicationName, changedItem, oldValue, newValue);
    }

    /** Call this inside the same transaction as the change itself. oldValue is null when there was none. */
    public void save(String changedBy, String action, String applicationName, String changedItem,
                     String oldValue, String newValue) {
        database.sql("""
                INSERT INTO audit_event (changed_by, action, application_name, changed_item, old_value, new_value)
                VALUES (:changedBy, :action, :applicationName, :changedItem, :oldValue, :newValue)
                """)
                .param("changedBy", changedBy, Types.VARCHAR)
                .param("action", action)
                .param("applicationName", applicationName, Types.VARCHAR)
                .param("changedItem", changedItem)
                .param("oldValue", oldValue, Types.VARCHAR)
                .param("newValue", newValue)
                .update();
    }
}
