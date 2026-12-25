package com.ainexus.nexusgateway.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

/** Tests when the breaker opens. Redis is a pretend one here. */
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
    void oneSuccessStartsTheCountAgain() {
        breaker.recordSuccess("CLAUDE");

        verify(redis).delete("circuit:CLAUDE:failures");
    }

    @Test
    void isClosedWhenRedisIsDown() {
        when(redis.hasKey(anyString())).thenThrow(new RedisConnectionFailureException("down"));
        when(redis.opsForValue()).thenThrow(new RedisConnectionFailureException("down"));

        breaker.recordFailure("CLAUDE");

        assertThat(breaker.isOpen("CLAUDE")).isFalse();
    }
}
