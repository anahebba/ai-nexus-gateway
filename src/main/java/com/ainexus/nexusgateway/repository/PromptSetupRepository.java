package com.ainexus.nexusgateway.repository;

import com.ainexus.nexusgateway.dto.PromptSetup;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Reads all prompt versions of one app for the console, newest first. */
@Repository
public class PromptSetupRepository {

    private final JdbcClient database;

    public PromptSetupRepository(JdbcClient database) {
        this.database = database;
    }

    public List<PromptSetup> findAll(UUID applicationId) {
        return database.sql("""
                SELECT u.use_case_key, u.description, p.version, c.is_active,
                       p.system_template, p.user_template, c.provider, c.model, c.max_tokens,
                       c.backup_provider, c.backup_model
                FROM use_case_config c
                JOIN prompt_version p ON p.id = c.prompt_version_id
                JOIN use_case u ON u.id = c.use_case_id
                WHERE u.application_id = :applicationId
                ORDER BY u.use_case_key, p.version DESC
                """)
                .param("applicationId", applicationId)
                .query((row, number) -> new PromptSetup(
                        row.getString("use_case_key"), row.getString("description"),
                        row.getInt("version"), row.getBoolean("is_active"),
                        row.getString("system_template"), row.getString("user_template"),
                        row.getString("provider"), row.getString("model"), row.getInt("max_tokens"),
                        row.getString("backup_provider"), row.getString("backup_model")))
                .list();
    }
}
