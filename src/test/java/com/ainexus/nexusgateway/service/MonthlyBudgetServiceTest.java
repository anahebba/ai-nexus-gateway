package com.ainexus.nexusgateway.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ainexus.nexusgateway.dto.BudgetReservation;
import com.ainexus.nexusgateway.entity.Application;
import com.ainexus.nexusgateway.repository.ExecutionLogRepository;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

/** Tests holding money, paying the real cost and giving money back. Redis is a pretend one here. */
class MonthlyBudgetServiceTest {

    private static final BigDecimal HIGHEST_COST = new BigDecimal("0.000760");

    private final Application app = mock(Application.class);
    private final ExecutionLogRepository logs = mock(ExecutionLogRepository.class);
    @SuppressWarnings("unchecked")
    private final ValueOperations<String, String> values = mock(ValueOperations.class);

    @BeforeEach
    void setUp() {
        when(app.getId()).thenReturn(UUID.randomUUID());
        when(app.getMonthlyBudgetUsd()).thenReturn(new BigDecimal("1.00"));
    }

    @Test
    void holdsTheHighestCostAndThenPaysOnlyTheRealCost() {
        MonthlyBudgetService service = serviceWhereRedisAnswers(true, 1L);

        BudgetReservation reservation = service.reserve(app, HIGHEST_COST);
        service.replaceWithRealCost(reservation, new BigDecimal("0.000102"));

        assertThat(reservation.microDollars()).isEqualTo(760);
        verify(values).increment(reservation.redisKey(), 102L - 760L);
    }

    @Test
    void stopsTheCallWhenTheBudgetIsUsedUp() {
        MonthlyBudgetService service = serviceWhereRedisAnswers(true, 0L);

        assertThatThrownBy(() -> service.reserve(app, HIGHEST_COST))
                .hasMessage("This app has used its AI budget for this month");
    }

    @Test
    void startsFromTheExecutionLogWhenRedisKnowsNothing() {
        when(logs.findCostSince(any(), any())).thenReturn(new BigDecimal("0.001234"));

        BudgetReservation reservation = serviceWhereRedisAnswers(false, 1L).reserve(app, HIGHEST_COST);

        verify(values).setIfAbsent(eq(reservation.redisKey()), eq("1234"), any(Duration.class));
    }

    @Test
    void allowsTheCallWhenRedisIsDown() {
        StringRedisTemplate brokenRedis = mock(StringRedisTemplate.class, call -> {
            throw new RedisConnectionFailureException("down");
        });
        MonthlyBudgetService service = new MonthlyBudgetService(brokenRedis, logs);

        BudgetReservation reservation = service.reserve(app, HIGHEST_COST);
        service.giveBack(reservation);

        assertThat(reservation.redisKey()).isNull();
        verifyNoInteractions(values);
    }

    private MonthlyBudgetService serviceWhereRedisAnswers(boolean monthIsKnown, long reserved) {
        StringRedisTemplate redis = mock(StringRedisTemplate.class, call -> switch (call.getMethod().getName()) {
            case "hasKey" -> monthIsKnown;
            case "execute" -> reserved;
            case "opsForValue" -> values;
            default -> null;
        });
        return new MonthlyBudgetService(redis, logs);
    }
}
