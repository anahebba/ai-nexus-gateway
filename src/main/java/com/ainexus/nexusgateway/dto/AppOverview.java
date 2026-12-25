package com.ainexus.nexusgateway.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Everything on the overview page of one app. */
public record AppOverview(List<Day> days, List<UseCaseTotal> useCases, List<ProviderTotal> answeredBy,
                          long savedAnswers, Budget budget, List<Route> routes) {

    public record Day(LocalDate day, long calls, long failed, BigDecimal costUsd) {}

    public record UseCaseTotal(String useCase, long calls, long failed, BigDecimal costUsd, long averageMs) {}

    public record ProviderTotal(String provider, long calls) {}

    public record Budget(BigDecimal limitUsd, BigDecimal spentUsd) {}

    // Where a call goes. state is CLOSED (all is well), OPEN (down), HALF_OPEN (one call checks) or UNKNOWN
    public record Route(String useCase, String provider, String model, String state,
                        String backupProvider, String backupModel) {}
}
