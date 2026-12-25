package com.ainexus.nexusgateway.service;

import com.ainexus.nexusgateway.dto.AppOverview;
import com.ainexus.nexusgateway.dto.AppOverview.Budget;
import com.ainexus.nexusgateway.dto.AppOverview.Day;
import com.ainexus.nexusgateway.dto.AppOverview.Route;
import com.ainexus.nexusgateway.dto.PromptSetup;
import com.ainexus.nexusgateway.entity.Application;
import com.ainexus.nexusgateway.repository.AppOverviewRepository;
import com.ainexus.nexusgateway.repository.ExecutionLogRepository;
import com.ainexus.nexusgateway.repository.PromptSetupRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/** Collects the numbers for the overview page: the last 14 days, the budget, and where the calls go. */
@Service
public class AppOverviewService {

    private static final int DAYS = 14;

    private final AppOverviewRepository totals;
    private final PromptSetupRepository setups;
    private final ExecutionLogRepository logs;
    private final ProviderCircuitBreaker circuitBreaker;
    private final ZoneId timeZone;

    public AppOverviewService(AppOverviewRepository totals, PromptSetupRepository setups,
                              ExecutionLogRepository logs, ProviderCircuitBreaker circuitBreaker,
                              @Value("${nexus.reports.time-zone}") String timeZone) {
        this.totals = totals;
        this.setups = setups;
        this.logs = logs;
        this.circuitBreaker = circuitBreaker;
        this.timeZone = ZoneId.of(timeZone);
    }

    public AppOverview overviewOf(Application app) {
        LocalDate firstDay = LocalDate.now(timeZone).minusDays(DAYS - 1);
        OffsetDateTime since = firstDay.atStartOfDay(timeZone).toOffsetDateTime();
        return new AppOverview(
                withEmptyDays(firstDay, totals.days(app.getId(), since, timeZone.getId())),
                totals.useCases(app.getId(), since),
                totals.answeredBy(app.getId(), since),
                totals.savedAnswers(app.getId(), since),
                budgetOf(app),
                routesOf(app));
    }

    // A day without calls must be a gap in the chart, and not be missing
    private List<Day> withEmptyDays(LocalDate firstDay, List<Day> found) {
        Map<LocalDate, Day> byDay = found.stream().collect(Collectors.toMap(Day::day, Function.identity()));
        List<Day> all = new ArrayList<>();
        for (int i = 0; i < DAYS; i++) {
            LocalDate day = firstDay.plusDays(i);
            all.add(byDay.getOrDefault(day, new Day(day, 0, 0, BigDecimal.ZERO)));
        }
        return all;
    }

    // The budget month follows world time, exactly as in MonthlyBudgetService
    private Budget budgetOf(Application app) {
        BigDecimal spent = logs.findCostSince(app.getId(),
                YearMonth.now(ZoneOffset.UTC).atDay(1).atStartOfDay(ZoneOffset.UTC).toInstant());
        return new Budget(app.getMonthlyBudgetUsd(), spent == null ? BigDecimal.ZERO : spent);
    }

    private List<Route> routesOf(Application app) {
        return setups.findAll(app.getId()).stream()
                .filter(PromptSetup::active)
                .map(setup -> new Route(setup.useCase(), setup.provider(), setup.model(),
                        circuitBreaker.stateOf(setup.provider()).name(),
                        setup.backupProvider(), setup.backupModel()))
                .toList();
    }
}
