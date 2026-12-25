package com.ainexus.nexusgateway.repository;

import com.ainexus.nexusgateway.dto.AuditEntry;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Adds and reads records of changes. There is no edit or delete here, and Postgres refuses both. */
@Repository
public class AuditEventRepository {

    private final JdbcClient database;

    public AuditEventRepository(JdbcClient database) {
        this.database = database;
    }

    /**
     * Call this inside the same transaction as the change itself. oldValue is null when there was none,
     * and changedBy is null when the admin key was used.
     */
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

    public List<AuditEntry> findLatest(int howMany) {
        return database.sql("""
                SELECT happened_at, changed_by, action, application_name, changed_item, old_value, new_value
                FROM audit_event ORDER BY happened_at DESC LIMIT :howMany
                """)
                .param("howMany", howMany)
                .query((row, number) -> new AuditEntry(
                        row.getObject("happened_at", OffsetDateTime.class).toInstant(),
                        row.getString("changed_by"), row.getString("action"), row.getString("application_name"),
                        row.getString("changed_item"), row.getString("old_value"), row.getString("new_value")))
                .list();
    }
}
