package com.ainexus.nexusgateway.service;

import java.time.Duration;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

/**
 * Remembers that a provider is down, so that we stop asking it for a while.
 * Closed = everyone may ask. Open = nobody asks. Half-open = one call checks if the provider is back.
 * The state is in Redis, so every copy of Nexus sees it.
 */
@Service
public class ProviderCircuitBreaker {

    public enum Decision { ASK, ASK_AS_TEST, DO_NOT_ASK }
    public enum State { CLOSED, OPEN, HALF_OPEN, UNKNOWN }

    private static final Logger log = LoggerFactory.getLogger(ProviderCircuitBreaker.class);
    // Failures from long ago should not open the breaker today
    private static final Duration FORGET_FAILURES_AFTER = Duration.ofMinutes(5);
    // How long we remember that the provider was down and nobody has seen it work again
    private static final Duration REMEMBER_IT_WAS_DOWN_FOR = Duration.ofHours(1);
    // If the test call never comes back, another call may test after this time
    private static final Duration TEST_CALL_LIMIT = Duration.ofSeconds(60);

    private final StringRedisTemplate redis;
    private final int failuresToOpen;
    private final Duration openFor;

    public ProviderCircuitBreaker(StringRedisTemplate redis,
                                  @Value("${nexus.circuit-breaker.failures-to-open}") int failuresToOpen,
                                  @Value("${nexus.circuit-breaker.open-seconds}") long openSeconds) {
        this.redis = redis;
        this.failuresToOpen = failuresToOpen;
        this.openFor = Duration.ofSeconds(openSeconds);
    }

    public Decision mayAsk(String provider) {
        try {
            if (exists(openKey(provider))) {
                return Decision.DO_NOT_ASK;
            }
            if (!exists(wasDownKey(provider))) {
                return Decision.ASK;
            }
            // Half-open: Redis lets only the first call write this note, and that call is the test
            Boolean first = redis.opsForValue().setIfAbsent(testKey(provider), "yes", TEST_CALL_LIMIT);
            return Boolean.TRUE.equals(first) ? Decision.ASK_AS_TEST : Decision.DO_NOT_ASK;
        } catch (DataAccessException e) {
            log.warn("Could not read the circuit breaker, so the provider is asked: {}", e.getMessage());
            return Decision.ASK;
        }
    }

    /** Only for showing it in the console. It changes nothing. */
    public State stateOf(String provider) {
        try {
            if (exists(openKey(provider))) {
                return State.OPEN;
            }
            return exists(wasDownKey(provider)) ? State.HALF_OPEN : State.CLOSED;
        } catch (DataAccessException e) {
            return State.UNKNOWN;
        }
    }

    public void recordSuccess(String provider) {
        try {
            redis.delete(failuresKey(provider));
            Long removed = redis.delete(List.of(
                    openKey(provider), wasDownKey(provider), testKey(provider)));
            if (removed != null && removed > 0) {
                log.info("{} works again", provider);
            }
        } catch (DataAccessException e) {
            log.warn("Could not update the circuit breaker: {}", e.getMessage());
        }
    }

    public void recordFailure(String provider) {
        try {
            if (exists(openKey(provider))) {
                return;   // a late answer from a call that started before it opened
            }
            if (exists(wasDownKey(provider))) {
                log.warn("{} is still down", provider);
                open(provider);
                return;
            }
            Long failuresInARow = redis.opsForValue().increment(failuresKey(provider));
            redis.expire(failuresKey(provider), FORGET_FAILURES_AFTER);
            if (failuresInARow != null && failuresInARow >= failuresToOpen) {
                log.error("{} failed {} times in a row", provider, failuresInARow);
                open(provider);
            }
        } catch (DataAccessException e) {
            log.warn("Could not update the circuit breaker: {}", e.getMessage());
        }
    }

    private void open(String provider) {
        redis.opsForValue().set(wasDownKey(provider), "yes", REMEMBER_IT_WAS_DOWN_FOR);
        redis.opsForValue().set(openKey(provider), "yes", openFor);
        redis.delete(List.of(failuresKey(provider), testKey(provider)));
        log.warn("{} is not asked for the next {} seconds", provider, openFor.toSeconds());
    }

    private boolean exists(String redisKey) {
        return Boolean.TRUE.equals(redis.hasKey(redisKey));
    }

    private String failuresKey(String provider) { return "circuit:" + provider + ":failures"; }
    private String openKey(String provider) { return "circuit:" + provider + ":open"; }
    private String wasDownKey(String provider) { return "circuit:" + provider + ":was-down"; }
    private String testKey(String provider) { return "circuit:" + provider + ":test"; }
}
