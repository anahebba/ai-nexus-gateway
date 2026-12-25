package com.ainexus.nexusgateway.repository;

import com.ainexus.nexusgateway.dto.AppSummary;
import com.ainexus.nexusgateway.dto.ModelChoice;
import com.ainexus.nexusgateway.dto.NewAiJob;
import java.math.BigDecimal;
import java.sql.Types;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** The SQL that adds apps, keys, AI jobs and prompt versions. Before the console, this was written by hand. */
@Repository
public class AppRegistrationRepository {

    private final JdbcClient database;

    public AppRegistrationRepository(JdbcClient database) {
        this.database = database;
    }

    public List<AppSummary> findSummaries(OffsetDateTime monthStart) {
        return database.sql("""
                SELECT a.name, a.monthly_budget_usd,
                       (SELECT count(*) FROM use_case u WHERE u.application_id = a.id) AS ai_jobs,
                       COALESCE(month.cost_usd, 0) AS spent, COALESCE(month.calls, 0) AS calls,
                       (SELECT max(created_at) FROM execution_log l WHERE l.application_id = a.id) AS last_call_at,
                       (SELECT max(created_at) FROM api_key k
                        WHERE k.application_id = a.id AND k.status = 'ACTIVE') AS key_created_at
                FROM application a
                LEFT JOIN (SELECT application_id, sum(cost_usd) AS cost_usd, count(*) AS calls
                           FROM execution_log WHERE created_at >= :monthStart
                           GROUP BY application_id) month ON month.application_id = a.id
                ORDER BY a.name
                """)
                .param("monthStart", monthStart)
                .query((row, number) -> new AppSummary(row.getString("name"),
                        row.getBigDecimal("monthly_budget_usd"), row.getBigDecimal("spent"),
                        row.getLong("ai_jobs"), row.getLong("calls"),
                        toInstant(row.getObject("last_call_at", OffsetDateTime.class)),
                        toInstant(row.getObject("key_created_at", OffsetDateTime.class))))
                .list();
    }

    /** Returns false when there is an app with this name already. */
    public boolean addApp(UUID id, String name, BigDecimal budgetUsd) {
        return database.sql("""
                INSERT INTO application (id, name, monthly_budget_usd) VALUES (:id, :name, :budget)
                ON CONFLICT DO NOTHING
                """)
                .param("id", id).param("name", name).param("budget", budgetUsd).update() == 1;
    }

    public void addKey(UUID applicationId, String keyHash) {
        database.sql("INSERT INTO api_key (application_id, key_hash) VALUES (:app, :hash)")
                .param("app", applicationId).param("hash", keyHash).update();
    }

    public void switchOffKeys(UUID applicationId) {
        database.sql("UPDATE api_key SET status = 'REPLACED' WHERE application_id = :app AND status = 'ACTIVE'")
                .param("app", applicationId).update();
    }

    public List<ModelChoice> findModels() {
        return database.sql("""
                SELECT DISTINCT ON (provider, model) provider, model, input_per_1k, output_per_1k
                FROM model_price WHERE valid_from <= now()
                ORDER BY provider, model, valid_from DESC
                """)
                .query((row, number) -> new ModelChoice(row.getString("provider"), row.getString("model"),
                        row.getBigDecimal("input_per_1k"), row.getBigDecimal("output_per_1k")))
                .list();
    }

    /** Returns empty when the app has a job with this name already. */
    public Optional<UUID> addUseCase(UUID applicationId, String useCaseKey, String description) {
        return database.sql("""
                INSERT INTO use_case (application_id, use_case_key, description)
                VALUES (:app, :useCase, :description)
                ON CONFLICT DO NOTHING RETURNING id
                """)
                .param("app", applicationId).param("useCase", useCaseKey)
                .param("description", description, Types.VARCHAR)
                .query(UUID.class).optional();
    }

    public Optional<UUID> findUseCase(UUID applicationId, String useCaseKey) {
        return database.sql("SELECT id FROM use_case WHERE application_id = :app AND use_case_key = :useCase")
                .param("app", applicationId).param("useCase", useCaseKey)
                .query(UUID.class).optional();
    }

    /** Adds the next version and returns its number. */
    public int addPrompt(UUID promptId, UUID useCaseId, String systemPrompt, String userPrompt) {
        return database.sql("""
                INSERT INTO prompt_version (id, use_case_id, version, system_template, user_template)
                SELECT :id, :useCase, COALESCE(max(version), 0) + 1, :systemPrompt, :userPrompt
                FROM prompt_version WHERE use_case_id = :useCase
                RETURNING version
                """)
                .param("id", promptId).param("useCase", useCaseId)
                .param("systemPrompt", systemPrompt, Types.VARCHAR).param("userPrompt", userPrompt)
                .query(Integer.class).single();
    }

    public void addActiveSetup(UUID useCaseId, UUID promptId, NewAiJob job) {
        database.sql("""
                INSERT INTO use_case_config (use_case_id, prompt_version_id, provider, model, max_tokens,
                                             backup_provider, backup_model, is_active)
                VALUES (:useCase, :prompt, :provider, :model, :maxTokens, :backupProvider, :backupModel, true)
                """)
                .param("useCase", useCaseId).param("prompt", promptId)
                .param("provider", job.provider()).param("model", job.model()).param("maxTokens", job.maxTokens())
                .param("backupProvider", job.backupProvider(), Types.VARCHAR)
                .param("backupModel", job.backupModel(), Types.VARCHAR)
                .update();
    }

    /** The new prompt gets the same model, limit and backup as the one in use, and is not switched on yet. */
    public boolean addSetupLikeTheActiveOne(UUID useCaseId, UUID promptId) {
        return database.sql("""
                INSERT INTO use_case_config (use_case_id, prompt_version_id, provider, model, max_tokens,
                                             backup_provider, backup_model, is_active)
                SELECT use_case_id, :prompt, provider, model, max_tokens, backup_provider, backup_model, false
                FROM use_case_config WHERE use_case_id = :useCase AND is_active
                """)
                .param("useCase", useCaseId).param("prompt", promptId).update() == 1;
    }

    public void changeBackup(UUID useCaseId, String backupProvider, String backupModel) {
        database.sql("""
                UPDATE use_case_config SET backup_provider = :provider, backup_model = :model
                WHERE use_case_id = :useCase
                """)
                .param("provider", backupProvider, Types.VARCHAR).param("model", backupModel, Types.VARCHAR)
                .param("useCase", useCaseId).update();
    }

    private Instant toInstant(OffsetDateTime time) {
        return time == null ? null : time.toInstant();
    }
}
