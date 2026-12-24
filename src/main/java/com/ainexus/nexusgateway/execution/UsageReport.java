package com.ainexus.nexusgateway.execution;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record UsageReport(String application, long calls, long successful, long unsuccessful,
                          BigDecimal costUsd, long averageLatencyMs, List<Call> recentCalls) {

    public record Call(Instant time, String useCase, String provider, String model,
                       Integer promptVersion, Integer inputTokens, Integer outputTokens,
                       BigDecimal costUsd, Long latencyMs, String status, String error) {}
}
