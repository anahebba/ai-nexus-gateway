package com.ainexus.nexusgateway.repository;

import com.ainexus.nexusgateway.dto.AppOverview.Day;
import com.ainexus.nexusgateway.dto.AppOverview.ProviderTotal;
import com.ainexus.nexusgateway.dto.AppOverview.UseCaseTotal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Adds up the calls of the last days. It reads the execution log, because the hourly totals
 * need Kafka, and there is no Kafka online.
 */
@Repository
public class AppOverviewRepository {

    private final JdbcClient database;

    public AppOverviewRepository(JdbcClient database) {
        this.database = database;
    }

    /** Only days with calls. The service adds the empty ones. */
    public List<Day> days(UUID applicationId, OffsetDateTime since, String timeZone) {
        return database.sql("""
                SELECT CAST(created_at AT TIME ZONE :timeZone AS date) AS day,
                       count(*) AS calls,
                       count(*) FILTER (WHERE status <> 'SUCCESS') AS failed,
                       COALESCE(sum(cost_usd), 0) AS cost_usd
                FROM execution_log
                WHERE application_id = :applicationId AND created_at >= :since
                GROUP BY 1 ORDER BY 1
                """)
                .param("timeZone", timeZone).param("applicationId", applicationId).param("since", since)
                .query((row, number) -> new Day(row.getObject("day", LocalDate.class),
                        row.getLong("calls"), row.getLong("failed"), row.getBigDecimal("cost_usd")))
                .list();
    }

    public List<UseCaseTotal> useCases(UUID applicationId, OffsetDateTime since) {
        return database.sql("""
                SELECT use_case_key, count(*) AS calls,
                       count(*) FILTER (WHERE status <> 'SUCCESS') AS failed,
                       COALESCE(sum(cost_usd), 0) AS cost_usd,
                       COALESCE(round(avg(latency_ms) FILTER (WHERE latency_ms > 0)), 0) AS average_ms
                FROM execution_log
                WHERE application_id = :applicationId AND created_at >= :since
                GROUP BY use_case_key ORDER BY calls DESC, use_case_key
                """)
                .param("applicationId", applicationId).param("since", since)
                .query((row, number) -> new UseCaseTotal(row.getString("use_case_key"), row.getLong("calls"),
                        row.getLong("failed"), row.getBigDecimal("cost_usd"), row.getLong("average_ms")))
                .list();
    }

    /** Who really answered. Answers from Redis are not counted, because no AI was asked. */
    public List<ProviderTotal> answeredBy(UUID applicationId, OffsetDateTime since) {
        return database.sql("""
                SELECT provider, count(*) AS calls FROM execution_log
                WHERE application_id = :applicationId AND created_at >= :since
                  AND status = 'SUCCESS' AND latency_ms > 0 AND provider IS NOT NULL
                GROUP BY provider ORDER BY calls DESC, provider
                """)
                .param("applicationId", applicationId).param("since", since)
                .query((row, number) -> new ProviderTotal(row.getString("provider"), row.getLong("calls")))
                .list();
    }

    /** Answers that came from Redis: they took no time and used no tokens. */
    public long savedAnswers(UUID applicationId, OffsetDateTime since) {
        return database.sql("""
                SELECT count(*) FROM execution_log
                WHERE application_id = :applicationId AND created_at >= :since
                  AND status = 'SUCCESS' AND latency_ms = 0
                """)
                .param("applicationId", applicationId).param("since", since)
                .query(Long.class).single();
    }
}
