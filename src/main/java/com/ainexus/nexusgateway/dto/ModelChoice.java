package com.ainexus.nexusgateway.dto;

import java.math.BigDecimal;

/** A model that can be chosen for an AI job. Only models with a price are offered, or the cost would be unknown. */
public record ModelChoice(String provider, String model, BigDecimal inputPer1k, BigDecimal outputPer1k) {}
