package com.ainexus.nexusgateway.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.stubbing.Answer;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;

/** Tests what RateLimiter does with the answer of Redis. Redis itself is a pretend one here. */
class RateLimiterTest {

    @Test
    void allowsTheCallWhenTheAppHasCallsLeft() {
        RateLimiter rateLimiter = rateLimiterWhereRedisAnswers(call -> 0L);

        assertThatCode(() -> rateLimiter.stopIfTooManyCalls(UUID.randomUUID()))
                .doesNotThrowAnyException();
    }

    @Test
    void stopsTheCallAndSaysHowLongToWait() {
        // 4,200 milliseconds must be rounded up to 5 seconds
        RateLimiter rateLimiter = rateLimiterWhereRedisAnswers(call -> 4200L);

        assertThatThrownBy(() -> rateLimiter.stopIfTooManyCalls(UUID.randomUUID()))
                .hasMessage("Too many calls. Try again in 5 seconds");
    }

    @Test
    void allowsTheCallWhenRedisIsDown() {
        RateLimiter rateLimiter = rateLimiterWhereRedisAnswers(call -> {
            throw new RedisConnectionFailureException("down");
        });

        assertThatCode(() -> rateLimiter.stopIfTooManyCalls(UUID.randomUUID()))
                .doesNotThrowAnyException();
    }

    // A pretend Redis that always gives the same answer
    private RateLimiter rateLimiterWhereRedisAnswers(Answer<Object> answer) {
        return new RateLimiter(mock(StringRedisTemplate.class, answer), 10, 6);
    }
}
