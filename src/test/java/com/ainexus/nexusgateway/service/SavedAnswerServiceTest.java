package com.ainexus.nexusgateway.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.ainexus.nexusgateway.dto.UseCaseSetup;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import tools.jackson.databind.json.JsonMapper;

/** Tests when two questions count as the same one. Redis is a pretend one here, and it is down. */
class SavedAnswerServiceTest {

    private static final UUID APP = UUID.randomUUID();

    private final StringRedisTemplate brokenRedis = mock(StringRedisTemplate.class, call -> {
        throw new RedisConnectionFailureException("down");
    });
    private final SavedAnswerService service =
            new SavedAnswerService(brokenRedis, JsonMapper.builder().build(), 60);

    @Test
    void theSameQuestionHasTheSameName() {
        assertThat(service.redisKeyFor(APP, setup("Be brief."), "UK, 120 people"))
                .isEqualTo(service.redisKeyFor(APP, setup("Be brief."), "UK, 120 people"));
    }

    @Test
    void anyChangeGivesANewName() {
        String name = service.redisKeyFor(APP, setup("Be brief."), "UK, 120 people");

        assertThat(service.redisKeyFor(APP, setup("Be brief."), "UK, 121 people")).isNotEqualTo(name);
        assertThat(service.redisKeyFor(APP, setup("Be friendly."), "UK, 120 people")).isNotEqualTo(name);
        assertThat(service.redisKeyFor(UUID.randomUUID(), setup("Be brief."), "UK, 120 people"))
                .isNotEqualTo(name);
    }

    @Test
    void worksWithoutRedis() {
        service.save("name", "answer");

        assertThat(service.find("name")).isNull();
    }

    private UseCaseSetup setup(String systemPrompt) {
        return new UseCaseSetup("FAKE", "fake-model", 200, 1, systemPrompt, "{{country}}", null, null);
    }
}
