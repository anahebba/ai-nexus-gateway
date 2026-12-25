package com.ainexus.nexusgateway.service;

import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

/**
 * Remembers that a provider is down, so that we stop asking it for a while.
 * Closed = calls go through. Open = no calls. The state is in Redis, so every copy of Nexus sees it.
 */
@Service
public class ProviderCircuitBreaker {

    private static final Logger log = LoggerFactory.getLogger(ProviderCircuitBreaker.class);
    // Failures from long ago should not open the breaker today
    private static final Duration FORGET_FAILURES_AFTER = Duration.ofMinutes(5);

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

    public boolean isOpen(String provider) {
        try {
            return Boolean.TRUE.equals(redis.hasKey(openKey(provider)));
        } catch (DataAccessException e) {
            log.warn("Could not read the circuit breaker, so the provider is asked: {}", e.getMessage());
            return false;
        }
    }

    public void recordSuccess(String provider) {
        try {
            redis.delete(failuresKey(provider));
        } catch (DataAccessException e) {
            log.warn("Could not update the circuit breaker: {}", e.getMessage());
        }
    }

    public void recordFailure(String provider) {
        if (isOpen(provider)) {
            return;   // a late answer from a call that started before it opened
        }
        try {
            Long failuresInARow = redis.opsForValue().increment(failuresKey(provider));
            redis.expire(failuresKey(provider), FORGET_FAILURES_AFTER);

            if (failuresInARow != null && failuresInARow >= failuresToOpen) {
                redis.opsForValue().set(openKey(provider), "yes", openFor);
                redis.delete(failuresKey(provider));
                log.error("{} failed {} times in a row. It is not asked for the next {} seconds",
                        provider, failuresInARow, openFor.toSeconds());
            }
        } catch (DataAccessException e) {
            log.warn("Could not update the circuit breaker: {}", e.getMessage());
        }
    }

    private String failuresKey(String provider) {
        return "circuit:" + provider + ":failures";
    }

    private String openKey(String provider) {
        return "circuit:" + provider + ":open";
    }
}
