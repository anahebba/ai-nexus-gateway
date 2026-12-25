package com.ainexus.nexusgateway.repository;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Plain SQL, because "add a row, or change it if it is there" is one simple statement in Postgres. */
@Repository
public class HourlyUsageTotalRepository {

    private final JdbcClient database;

    public HourlyUsageTotalRepository(JdbcClient database) {
        this.database = database;
    }

    /** Returns false when this call was counted before. */
    public boolean markAsCounted(UUID eventId) {
        int rowsAdded = database.sql("""
                INSERT INTO counted_call (event_id) VALUES (:eventId)
                ON CONFLICT DO NOTHING
                """)
                .param("eventId", eventId)
                .update();
        return rowsAdded == 1;
    }

    public void addOneCall(OffsetDateTime hourStart, UUID applicationId, String useCaseKey,
                           boolean failed, BigDecimal costUsd) {
        database.sql("""
                INSERT INTO hourly_usage_total AS total
                    (hour_start, application_id, use_case_key, calls, failed_calls, cost_usd)
                VALUES (:hourStart, :applicationId, :useCaseKey, 1, :failedCalls, :costUsd)
                ON CONFLICT (hour_start, application_id, use_case_key) DO UPDATE SET
                    calls = total.calls + 1,
                    failed_calls = total.failed_calls + excluded.failed_calls,
                    cost_usd = total.cost_usd + excluded.cost_usd
                """)
                .param("hourStart", hourStart)
                .param("applicationId", applicationId)
                .param("useCaseKey", useCaseKey)
                .param("failedCalls", failed ? 1 : 0)
                .param("costUsd", costUsd)
                .update();
    }
}
