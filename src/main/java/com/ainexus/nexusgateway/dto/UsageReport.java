package com.ainexus.nexusgateway.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** The numbers on the usage page: the totals of one app, and its latest calls. */
public record UsageReport(String application, long calls, long successful, long unsuccessful,
                          BigDecimal costUsd, long averageLatencyMs, List<Call> recentCalls) {

    // One row of the table. The prompt and answer are left out, because they can hold private data
    public record Call(Instant time, String useCase, String provider, String model,
                       Integer promptVersion, Integer inputTokens, Integer outputTokens,
                       BigDecimal costUsd, Long latencyMs, String status, String error) {}
}
