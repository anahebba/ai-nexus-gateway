package com.ainexus.nexusgateway.service;

import com.ainexus.nexusgateway.exception.NexusException;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Service;

/**
 * Step 2 of every call: stops an app that makes too many calls in a short time.
 * This class only asks and acts. The decision is made in resources/check-rate-limit.lua, inside Redis.
 */
@Service
public class RateLimiter {

    private static final Logger log = LoggerFactory.getLogger(RateLimiter.class);
    // The rule that Redis runs. The token bucket algorithm is inside this file
    private static final RedisScript<Long> CHECK_RATE_LIMIT =
            RedisScript.of(new ClassPathResource("check-rate-limit.lua"), Long.class);

    private final StringRedisTemplate redis;
    // The most calls an app can have saved up
    private final int maxCalls;
    // How long until the app gets one more call
    private final long millisPerNewCall;

    public RateLimiter(StringRedisTemplate redis,
                       @Value("${nexus.rate-limit.max-calls}") int maxCalls,
                       @Value("${nexus.rate-limit.seconds-per-new-call}") int secondsPerNewCall) {
        this.redis = redis;
        this.maxCalls = maxCalls;
        this.millisPerNewCall = secondsPerNewCall * 1000L;
    }

    /** Does nothing if the app may call now. Otherwise it stops the call with status 429. */
    public void stopIfTooManyCalls(UUID applicationId) {
        // 0 = allowed. Any other number = how long to wait
        long millisToWait = askRedis("rate-limit:" + applicationId);
        if (millisToWait > 0) {
            long secondsToWait = (millisToWait + 999) / 1000;   // round up
            throw new NexusException(429, "TOO_MANY_REQUESTS",
                    "Too many calls. Try again in " + secondsToWait + " seconds");
        }
    }

    private long askRedis(String redisKey) {
        try {
            // Send the script to Redis with the key of this app (KEYS[1])
            // and our two numbers (ARGV[1] and ARGV[2])
            Long millisToWait = redis.execute(CHECK_RATE_LIMIT, List.of(redisKey),
                    String.valueOf(maxCalls), String.valueOf(millisPerNewCall));
            return millisToWait == null ? 0 : millisToWait;
        } catch (DataAccessException e) {
            // Our choice: keep working without a limit while Redis is down.
            // The spending limit at Anthropic is the backup
            log.warn("Redis is not available, so the call is allowed: {}", e.getMessage());
            return 0;
        }
    }
}
