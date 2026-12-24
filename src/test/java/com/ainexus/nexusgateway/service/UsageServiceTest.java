package com.ainexus.nexusgateway.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.ainexus.nexusgateway.dto.UsageReport;
import com.ainexus.nexusgateway.entity.Application;
import com.ainexus.nexusgateway.entity.ExecutionLog;
import com.ainexus.nexusgateway.repository.ExecutionLogRepository.Totals;
import com.ainexus.nexusgateway.repository.ExecutionLogRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests the numbers of the usage page. */
class UsageServiceTest {

    private final UUID appId = UUID.randomUUID();
    private final ExecutionLogRepository logs = mock(ExecutionLogRepository.class);
    private final Totals totals = mock(Totals.class);
    private UsageService service;

    @BeforeEach
    void setUp() {
        Application app = mock(Application.class);
        when(app.getId()).thenReturn(appId);
        when(app.getName()).thenReturn("salary-app");
        ApiKeyService apiKeys = mock(ApiKeyService.class);
        when(apiKeys.authenticate("key")).thenReturn(app);
        when(logs.findTotals(appId)).thenReturn(totals);
        service = new UsageService(apiKeys, logs);
    }

    @Test
    void addsUpTheCallsOfTheAppThatOwnsTheKey() {
        ExecutionLog log = new ExecutionLog(appId, "insights.country_pay");
        log.success(130, 194, new BigDecimal("0.000110"), 4394);
        when(totals.getCalls()).thenReturn(5L);
        when(totals.getSuccessful()).thenReturn(3L);
        when(totals.getCostUsd()).thenReturn(new BigDecimal("0.000500"));
        when(totals.getAverageLatencyMs()).thenReturn(2500.4);
        when(logs.findTop20ByApplicationIdOrderByCreatedAtDesc(appId)).thenReturn(List.of(log));

        UsageReport report = service.report("key");

        assertThat(report.application()).isEqualTo("salary-app");
        assertThat(report.unsuccessful()).isEqualTo(2);
        assertThat(report.averageLatencyMs()).isEqualTo(2500);
        assertThat(report.recentCalls()).singleElement()
                .satisfies(call -> assertThat(call.outputTokens()).isEqualTo(194));
    }

    @Test
    void showsZerosForAnAppWithNoCalls() {
        when(totals.getCalls()).thenReturn(0L);
        when(totals.getSuccessful()).thenReturn(null);
        when(totals.getCostUsd()).thenReturn(null);
        when(totals.getAverageLatencyMs()).thenReturn(null);

        UsageReport report = service.report("key");

        assertThat(report.calls()).isZero();
        assertThat(report.costUsd()).isZero();
        assertThat(report.recentCalls()).isEmpty();
    }
}
