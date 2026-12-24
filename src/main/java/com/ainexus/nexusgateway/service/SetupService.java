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

@Service
public class SetupService {

    private static final Logger log = LoggerFactory.getLogger(SetupService.class);
    private static final Duration KEEP_FOR = Duration.ofSeconds(60);

    private final StringRedisTemplate redis;
    private final UseCaseConfigRepository configs;
    private final JsonMapper json;

    public SetupService(StringRedisTemplate redis, UseCaseConfigRepository configs, JsonMapper json) {
        this.redis = redis;
        this.configs = configs;
        this.json = json;
    }

    public UseCaseSetup find(UUID applicationId, String useCaseKey) {
        String name = nameOf(applicationId, useCaseKey);

        UseCaseSetup copy = look(name);
        if (copy != null) {
            log.info("HIT {}", name);
            return copy;
        }

        log.info("MISS {}", name);
        UseCaseSetup fresh = fetch(applicationId, useCaseKey);
        keep(name, fresh);
        return fresh;
    }

    /** Call this after the setup has changed in Postgres. */
    public void forget(UUID applicationId, String useCaseKey) {
        String name = nameOf(applicationId, useCaseKey);
        try {
            redis.delete(name);
            log.info("CLEARED {}", name);
        } catch (DataAccessException e) {
            log.warn("Could not clear Redis, the old copy ends by itself: {}", e.getMessage());
        }
    }

    private String nameOf(UUID applicationId, String useCaseKey) {
        return "config:" + applicationId + ":" + useCaseKey;
    }

    private UseCaseSetup look(String name) {
        try {
            String text = redis.opsForValue().get(name);
            return text == null ? null : json.readValue(text, UseCaseSetup.class);
        } catch (DataAccessException | JacksonException e) {
            log.warn("Could not read from Redis, using Postgres: {}", e.getMessage());
            return null;
        }
    }

    private UseCaseSetup fetch(UUID applicationId, String useCaseKey) {
        UseCaseConfig config = configs.findActive(applicationId, useCaseKey)
                .orElseThrow(() -> new NexusException(404, "USE_CASE_NOT_FOUND",
                        "No active setup for use case: " + useCaseKey));
        PromptVersion prompt = config.getPromptVersion();
        return new UseCaseSetup(config.getProvider(), config.getModel(), config.getMaxTokens(),
                prompt.getVersion(), prompt.getSystemTemplate(), prompt.getUserTemplate());
    }

    private void keep(String name, UseCaseSetup setup) {
        try {
            redis.opsForValue().set(name, json.writeValueAsString(setup), KEEP_FOR);
        } catch (DataAccessException e) {
            log.warn("Could not write to Redis: {}", e.getMessage());
        }
    }
}