package com.ainexus.nexusgateway.dto;

/** Money that is held for one call until the real cost is known. No redisKey means nothing is held. */
public record BudgetReservation(String redisKey, long microDollars) {}
