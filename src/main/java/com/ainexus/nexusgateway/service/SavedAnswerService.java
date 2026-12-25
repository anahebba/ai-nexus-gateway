package com.ainexus.nexusgateway.service;

import com.ainexus.nexusgateway.dto.UseCaseSetup;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

/** Keeps AI answers in Redis for a while, so the same question is not paid for twice. */
@Service
public class SavedAnswerService {

    private static final Logger log = LoggerFactory.getLogger(SavedAnswerService.class);

    private final StringRedisTemplate redis;
    private final JsonMapper json;
    private final Duration keepAnswerFor;

    public SavedAnswerService(StringRedisTemplate redis, JsonMapper json,
                              @Value("${nexus.saved-answers.keep-minutes}") long keepMinutes) {
        this.redis = redis;
        this.json = json;
        this.keepAnswerFor = Duration.ofMinutes(keepMinutes);
    }

    /** Example: saved-answer:(app id):a91f3c... Any change in the question gives a new name. */
    public String redisKeyFor(UUID applicationId, UseCaseSetup setup, String userPrompt) {
        List<Object> question = Arrays.asList(setup.provider(), setup.model(), setup.maxTokens(),
                setup.systemPrompt(), userPrompt);
        return "saved-answer:" + applicationId + ":" + fingerprint(json.writeValueAsString(question));
    }

    /** Returns null when there is no saved answer. */
    public String find(String redisKey) {
        try {
            return redis.opsForValue().get(redisKey);
        } catch (DataAccessException e) {
            log.warn("Could not look for a saved answer, asking the AI: {}", e.getMessage());
            return null;
        }
    }

    public void save(String redisKey, String answer) {
        try {
            redis.opsForValue().set(redisKey, answer, keepAnswerFor);
        } catch (DataAccessException e) {
            log.warn("Could not save the answer: {}", e.getMessage());
        }
    }

    private String fingerprint(String text) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
