package com.ainexus.nexusgateway.repository;

import com.ainexus.nexusgateway.entity.ExecutionLog;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** Saves calls, and reads them back for the usage page. */
public interface ExecutionLogRepository extends JpaRepository<ExecutionLog, UUID> {

    /** The database does the adding up, so we never load every row into memory. */
    @Query("""
        select count(l) as calls,
               sum(case when l.status = 'SUCCESS' then 1 else 0 end) as successful,
               sum(l.costUsd) as costUsd,
               avg(l.latencyMs) as averageLatencyMs
        from ExecutionLog l
        where l.applicationId = :applicationId
        """)
    Totals findTotals(UUID applicationId);

    /** What an app has spent since a moment in time. Null when it has spent nothing. */
    @Query("""
        select sum(l.costUsd) from ExecutionLog l
        where l.applicationId = :applicationId and l.createdAt >= :since
        """)
    BigDecimal findCostSince(UUID applicationId, Instant since);

    /** Uses the index on (application_id, created_at) that V1 created. */
    List<ExecutionLog> findTop20ByApplicationIdOrderByCreatedAtDesc(UUID applicationId);

    /** The sum and average are null when the app has made no calls yet. */
    interface Totals {
        Long getCalls();
        Long getSuccessful();
        BigDecimal getCostUsd();
        Double getAverageLatencyMs();
    }
}
