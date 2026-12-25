package com.ainexus.nexusgateway.service;

import com.ainexus.nexusgateway.dto.UseCaseSetup;
import com.ainexus.nexusgateway.entity.PromptVersion;
import com.ainexus.nexusgateway.entity.UseCaseConfig;
import com.ainexus.nexusgateway.exception.NexusException;
import com.ainexus.nexusgateway.repository.UseCaseConfigRepository;
import java.time.Duration;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Step 3 of every call: which prompt, provider, model and token limit should be used?
 * It looks in Redis first, and asks Postgres only when Redis has no copy.
 * This pattern is called cache-aside.
 */
@Service
public class UseCaseSetupService {

    private static final Logger log = LoggerFactory.getLogger(UseCaseSetupService.class);
    // How long a copy stays in Redis. Shorter = fresher, longer = fewer trips to Postgres
    private static final Duration KEEP_COPY_FOR = Duration.ofSeconds(60);

    private final StringRedisTemplate redis;
    private final UseCaseConfigRepository configs;
    private final JsonMapper json;

    public UseCaseSetupService(StringRedisTemplate redis, UseCaseConfigRepository configs, JsonMapper json) {
        this.redis = redis;
        this.configs = configs;
        this.json = json;
    }

    public UseCaseSetup find(UUID applicationId, String useCaseKey) {
        String redisKey = redisKeyFor(applicationId, useCaseKey);

        // 1. Look in Redis
        UseCaseSetup savedCopy = readFromRedis(redisKey);
        if (savedCopy != null) {
            // Found a copy, so Postgres is not asked
            log.info("HIT {}", redisKey);
            return savedCopy;
        }

        log.info("MISS {}", redisKey);
        // 2. No copy: read the real setup from Postgres
        UseCaseSetup freshSetup = readFromPostgres(applicationId, useCaseKey);
        // 3. Save a copy for the next call
        saveToRedis(redisKey, freshSetup);
        return freshSetup;
    }

    /** Call this after the setup has changed in Postgres. */
    public void removeFromRedis(UUID applicationId, String useCaseKey) {
        String redisKey = redisKeyFor(applicationId, useCaseKey);
        try {
            redis.delete(redisKey);
            log.info("CLEARED {}", redisKey);
        } catch (DataAccessException e) {
            log.warn("Could not clear Redis, the old copy ends by itself: {}", e.getMessage());
        }
    }

    // Example: config:<app id>:insights.country_pay
    // The app id keeps the setups of different apps apart
    private String redisKeyFor(UUID applicationId, String useCaseKey) {
        return "config:" + applicationId + ":" + useCaseKey;
    }

    private UseCaseSetup readFromRedis(String redisKey) {
        try {
            String text = redis.opsForValue().get(redisKey);
            // Redis stores text, so the setup is saved as JSON and turned back into Java here
            return text == null ? null : json.readValue(text, UseCaseSetup.class);
        } catch (DataAccessException | JacksonException e) {
            // Redis is only a helper. When it is down, act as if there is no copy
            log.warn("Could not read from Redis, using Postgres: {}", e.getMessage());
            return null;
        }
    }

    private UseCaseSetup readFromPostgres(UUID applicationId, String useCaseKey) {
        UseCaseConfig config = configs.findActive(applicationId, useCaseKey)
                .orElseThrow(() -> new NexusException(404, "USE_CASE_NOT_FOUND",
                        "No active setup for use case: " + useCaseKey));
        PromptVersion prompt = config.getPromptVersion();
        return new UseCaseSetup(config.getProvider(), config.getModel(), config.getMaxTokens(),
                prompt.getVersion(), prompt.getSystemTemplate(), prompt.getUserTemplate(),
                config.getBackupProvider(), config.getBackupModel());
    }

    private void saveToRedis(String redisKey, UseCaseSetup setup) {
        try {
            redis.opsForValue().set(redisKey, json.writeValueAsString(setup), KEEP_COPY_FOR);
        } catch (DataAccessException e) {
            log.warn("Could not write to Redis: {}", e.getMessage());
        }
    }
}
