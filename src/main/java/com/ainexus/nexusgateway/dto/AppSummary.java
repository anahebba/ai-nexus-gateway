package com.ainexus.nexusgateway.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** One app on the apps page. lastCallAt is null when it has made no calls yet. */
public record AppSummary(String name, BigDecimal budgetUsd, BigDecimal spentThisMonthUsd, long aiJobs,
                         long callsThisMonth, Instant lastCallAt, Instant keyCreatedAt) {}
