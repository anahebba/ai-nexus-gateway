package com.ainexus.nexusgateway.service;

import com.ainexus.nexusgateway.dto.BudgetReservation;
import com.ainexus.nexusgateway.entity.Application;
import com.ainexus.nexusgateway.exception.NexusException;
import com.ainexus.nexusgateway.repository.ExecutionLogRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;

/**
 * Stops an app that has spent its money for this month.
 * Like a hotel deposit: hold the highest possible cost first, and correct it when the real cost is known.
 */
@Service
public class MonthlyBudgetService {

    private static final Logger log = LoggerFactory.getLogger(MonthlyBudgetService.class);
    private static final RedisScript<Long> RESERVE_BUDGET =
            RedisScript.of(new ClassPathResource("reserve-budget.lua"), Long.class);
    private static final Duration KEEP_MONTH_FOR = Duration.ofDays(40);

    private final StringRedisTemplate redis;
    private final ExecutionLogRepository logs;

    public MonthlyBudgetService(StringRedisTemplate redis, ExecutionLogRepository logs) {
        this.redis = redis;
        this.logs = logs;
    }

    /** Before the AI call: holds the highest possible cost, or stops the call with status 402. */
    public BudgetReservation reserve(Application app, BigDecimal highestCost) {
        YearMonth month = YearMonth.now(ZoneOffset.UTC);
        String redisKey = "budget-spent:" + app.getId() + ":" + month;
        long microDollars = toMicroDollars(highestCost);
        try {
            if (Boolean.FALSE.equals(redis.hasKey(redisKey))) {
                startFromExecutionLog(app, month, redisKey);
            }
            Long reserved = redis.execute(RESERVE_BUDGET, List.of(redisKey),
                    String.valueOf(toMicroDollars(app.getMonthlyBudgetUsd())),
                    String.valueOf(microDollars));
            if (reserved != null && reserved == 0) {
                throw new NexusException(402, "BUDGET_USED_UP",
                        "This app has used its AI budget for this month");
            }
            return new BudgetReservation(redisKey, microDollars);
        } catch (DataAccessException e) {
            log.warn("Could not check the budget, so the call is allowed: {}", e.getMessage());
            return new BudgetReservation(null, 0);
        }
    }

    /** After the AI call: replaces the held amount with the real cost. */
    public void replaceWithRealCost(BudgetReservation reservation, BigDecimal realCost) {
        addToSpent(reservation, toMicroDollars(realCost) - reservation.microDollars());
    }

    /** The AI call failed, so nothing was bought: give the held amount back. */
    public void giveBack(BudgetReservation reservation) {
        addToSpent(reservation, -reservation.microDollars());
    }

    private void addToSpent(BudgetReservation reservation, long microDollars) {
        if (reservation.redisKey() == null) {
            return;
        }
        try {
            redis.opsForValue().increment(reservation.redisKey(), microDollars);
        } catch (DataAccessException e) {
            log.warn("Could not update the budget: {}", e.getMessage());
        }
    }

    // A new month, or Redis lost its data: the real costs are always in Postgres
    private void startFromExecutionLog(Application app, YearMonth month, String redisKey) {
        Instant monthStart = month.atDay(1).atStartOfDay(ZoneOffset.UTC).toInstant();
        long spent = toMicroDollars(logs.findCostSince(app.getId(), monthStart));
        redis.opsForValue().setIfAbsent(redisKey, String.valueOf(spent), KEEP_MONTH_FOR);
    }

    // Whole numbers, because adding up decimals can go slightly wrong. 1 dollar = 1,000,000
    private long toMicroDollars(BigDecimal dollars) {
        return dollars == null ? 0
                : dollars.movePointRight(6).setScale(0, RoundingMode.UP).longValue();
    }
}
