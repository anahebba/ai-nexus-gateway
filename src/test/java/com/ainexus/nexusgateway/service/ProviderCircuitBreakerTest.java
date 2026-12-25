package com.ainexus.nexusgateway.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ainexus.nexusgateway.service.ProviderCircuitBreaker.Decision;
import com.ainexus.nexusgateway.service.ProviderCircuitBreaker.State;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

/** Tests when the breaker opens, and how it closes again. Redis is a pretend one here. */
class ProviderCircuitBreakerTest {

    private final StringRedisTemplate redis = mock(StringRedisTemplate.class);
    @SuppressWarnings("unchecked")
    private final ValueOperations<String, String> values = mock(ValueOperations.class);
    private final ProviderCircuitBreaker breaker = new ProviderCircuitBreaker(redis, 5, 30);

    @BeforeEach
    void setUp() {
        when(redis.opsForValue()).thenReturn(values);
    }

    @Test
    void staysClosedAfterFourFailures() {
        when(values.increment("circuit:CLAUDE:failures")).thenReturn(4L);

        breaker.recordFailure("CLAUDE");

        verify(values, never()).set(anyString(), anyString(), any(Duration.class));
    }

    @Test
    void opensForThirtySecondsAfterFiveFailures() {
        when(values.increment("circuit:CLAUDE:failures")).thenReturn(5L);

        breaker.recordFailure("CLAUDE");

        verify(values).set("circuit:CLAUDE:open", "yes", Duration.ofSeconds(30));
    }

    @Test
    void oneSuccessClosesItAndStartsTheCountAgain() {
        breaker.recordSuccess("CLAUDE");

        verify(redis).delete("circuit:CLAUDE:failures");
        verify(redis).delete(List.of(
                "circuit:CLAUDE:open", "circuit:CLAUDE:was-down", "circuit:CLAUDE:test"));
    }

    @Test
    void isClosedWhenRedisIsDown() {
        when(redis.hasKey(anyString())).thenThrow(new RedisConnectionFailureException("down"));
        when(redis.opsForValue()).thenThrow(new RedisConnectionFailureException("down"));

        breaker.recordFailure("CLAUDE");

        assertThat(breaker.mayAsk("CLAUDE")).isEqualTo(Decision.ASK);
    }

    @Test
    void nobodyAsksWhileItIsOpen() {
        when(redis.hasKey("circuit:CLAUDE:open")).thenReturn(true);

        assertThat(breaker.mayAsk("CLAUDE")).isEqualTo(Decision.DO_NOT_ASK);
    }

    @Test
    void onlyTheFirstCallTestsWhenItIsHalfOpen() {
        when(redis.hasKey("circuit:CLAUDE:was-down")).thenReturn(true);
        when(values.setIfAbsent(eq("circuit:CLAUDE:test"), anyString(), any(Duration.class)))
                .thenReturn(true, false);

        assertThat(breaker.mayAsk("CLAUDE")).isEqualTo(Decision.ASK_AS_TEST);
        assertThat(breaker.mayAsk("CLAUDE")).isEqualTo(Decision.DO_NOT_ASK);
    }

    @Test
    void showsItsStateToTheConsole() {
        assertThat(breaker.stateOf("CLAUDE")).isEqualTo(State.CLOSED);

        when(redis.hasKey("circuit:CLAUDE:was-down")).thenReturn(true);
        assertThat(breaker.stateOf("CLAUDE")).isEqualTo(State.HALF_OPEN);

        when(redis.hasKey("circuit:CLAUDE:open")).thenReturn(true);
        assertThat(breaker.stateOf("CLAUDE")).isEqualTo(State.OPEN);
    }

    @Test
    void oneFailedTestOpensItAgain() {
        when(redis.hasKey("circuit:CLAUDE:was-down")).thenReturn(true);

        breaker.recordFailure("CLAUDE");

        verify(values).set("circuit:CLAUDE:open", "yes", Duration.ofSeconds(30));
    }
}
