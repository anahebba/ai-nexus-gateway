package com.ainexus.nexusgateway.service;

import com.ainexus.nexusgateway.dto.UsageReport;
import com.ainexus.nexusgateway.entity.Application;
import com.ainexus.nexusgateway.entity.ExecutionLog;
import com.ainexus.nexusgateway.repository.ExecutionLogRepository.Totals;
import com.ainexus.nexusgateway.repository.ExecutionLogRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;

/** Builds the numbers for the usage page. */
@Service
public class UsageService {

    private final ApiKeyService apiKeys;
    private final ExecutionLogRepository logs;

    public UsageService(ApiKeyService apiKeys, ExecutionLogRepository logs) {
        this.apiKeys = apiKeys;
        this.logs = logs;
    }

    /** The app comes from the key, never from the request, so no app can ask for another's usage. */
    public UsageReport report(String rawKey) {
        return reportFor(apiKeys.authenticate(rawKey));
    }

    /** For the console. Check first that this person may see the app. */
    public UsageReport reportFor(Application app) {
        Totals totals = logs.findTotals(app.getId());

        // An app with no calls gets null for the sums, so we use 0 instead
        long calls = totals.getCalls();
        long successful = totals.getSuccessful() == null ? 0 : totals.getSuccessful();
        BigDecimal cost = totals.getCostUsd() == null ? BigDecimal.ZERO : totals.getCostUsd();
        long latency = totals.getAverageLatencyMs() == null
                ? 0 : Math.round(totals.getAverageLatencyMs());

        List<UsageReport.Call> recent = logs
                .findTop20ByApplicationIdOrderByCreatedAtDesc(app.getId()).stream()
                .map(this::toCall)
                .toList();

        return new UsageReport(app.getName(), calls, successful, calls - successful,
                cost, latency, recent);
    }

    // Copies only what the page needs, so a new private column cannot leak by accident
    private UsageReport.Call toCall(ExecutionLog log) {
        return new UsageReport.Call(log.getCreatedAt(), log.getUseCaseKey(), log.getProvider(),
                log.getModel(), log.getPromptVersion(), log.getInputTokens(),
                log.getOutputTokens(), log.getCostUsd(), log.getLatencyMs(),
                log.getStatus(), log.getErrorMessage());
    }
}
