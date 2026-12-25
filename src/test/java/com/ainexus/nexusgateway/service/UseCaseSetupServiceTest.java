package com.ainexus.nexusgateway.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ainexus.nexusgateway.dto.UseCaseSetup;
import com.ainexus.nexusgateway.entity.PromptVersion;
import com.ainexus.nexusgateway.entity.UseCaseConfig;
import com.ainexus.nexusgateway.exception.NexusException;
import com.ainexus.nexusgateway.repository.UseCaseConfigRepository;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import tools.jackson.databind.json.JsonMapper;

/** Tests when the setup comes from Redis and when it comes from Postgres. */
class UseCaseSetupServiceTest {

    private static final UseCaseSetup SETUP =
            new UseCaseSetup("FAKE", "fake-model", 200, 1, "Be brief.", "Hello {{name}}", null, null);

    private final UUID appId = UUID.randomUUID();
    private final String redisKey = "config:" + appId + ":greet";
    private final JsonMapper json = JsonMapper.builder().build();
    private final StringRedisTemplate redis = mock(StringRedisTemplate.class);
    @SuppressWarnings("unchecked")
    private final ValueOperations<String, String> values = mock(ValueOperations.class);
    private final UseCaseConfigRepository configs = mock(UseCaseConfigRepository.class);
    private final UseCaseSetupService service = new UseCaseSetupService(redis, configs, json);

    // Postgres has one use case called greet. Redis starts empty
    @BeforeEach
    void setUp() {
        when(redis.opsForValue()).thenReturn(values);
        PromptVersion prompt = mock(PromptVersion.class);
        when(prompt.getVersion()).thenReturn(1);
        when(prompt.getSystemTemplate()).thenReturn("Be brief.");
        when(prompt.getUserTemplate()).thenReturn("Hello {{name}}");
        UseCaseConfig config = mock(UseCaseConfig.class);
        when(config.getPromptVersion()).thenReturn(prompt);
        when(config.getProvider()).thenReturn("FAKE");
        when(config.getModel()).thenReturn("fake-model");
        when(config.getMaxTokens()).thenReturn(200);
        when(configs.findActive(appId, "greet")).thenReturn(Optional.of(config));
    }

    @Test
    void usesTheRedisCopyWithoutAskingPostgres() {
        when(values.get(redisKey)).thenReturn(json.writeValueAsString(SETUP));

        assertThat(service.find(appId, "greet")).isEqualTo(SETUP);
        verifyNoInteractions(configs);
    }

    @Test
    void asksPostgresAndSavesACopyFor60SecondsWhenRedisHasNone() {
        assertThat(service.find(appId, "greet")).isEqualTo(SETUP);
        verify(values).set(eq(redisKey), anyString(), eq(Duration.ofSeconds(60)));
    }

    @Test
    void usesPostgresWhenRedisIsDown() {
        when(redis.opsForValue()).thenThrow(new RedisConnectionFailureException("down"));

        assertThat(service.find(appId, "greet")).isEqualTo(SETUP);
    }

    @Test
    void doesNotSaveAnUnknownUseCase() {
        assertThatThrownBy(() -> service.find(appId, "unknown"))
                .isInstanceOf(NexusException.class);
        verify(values, never()).set(anyString(), anyString(), any(Duration.class));
    }
}
