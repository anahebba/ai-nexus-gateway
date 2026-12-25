package com.ainexus.nexusgateway.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ainexus.nexusgateway.dto.AppOverview.Day;
import com.ainexus.nexusgateway.dto.PromptSetup;
import com.ainexus.nexusgateway.entity.ExecutionLog;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

/** Runs the SQL of the console on the real database. The test rows are not kept. */
@SpringBootTest
@Transactional
class ConsoleQueriesTest {

    @Autowired private AppOverviewRepository overview;
    @Autowired private PromptSetupRepository setups;
    @Autowired private ApplicationRepository apps;
    @Autowired private ExecutionLogRepository logs;
    @Autowired private JdbcClient database;

    private final UUID appId = UUID.randomUUID();
    private final OffsetDateTime yesterday = OffsetDateTime.now().minusDays(1);

    @BeforeEach
    void addAnApp() {
        database.sql("INSERT INTO application (id, name, monthly_budget_usd) VALUES (:id, 'console-test-app', 5)")
                .param("id", appId).update();
    }

    @Test
    void addsUpTheCallsOfTheLastDays() {
        ExecutionLog answered = call();
        answered.setup(1, "OLLAMA", "small-model");
        answered.success(10, 20, new BigDecimal("0.000300"), 2000);
        ExecutionLog fromRedis = call();
        fromRedis.setup(1, "ANTHROPIC", "big-model");
        fromRedis.success(0, 0, BigDecimal.ZERO, 0);
        ExecutionLog failed = call();
        failed.failure("FAILED", "The AI provider took too long");
        logs.saveAllAndFlush(List.of(answered, fromRedis, failed));

        Day today = overview.days(appId, yesterday, "Asia/Kolkata").getLast();
        assertThat(today.calls()).isEqualTo(3);
        assertThat(today.failed()).isEqualTo(1);
        assertThat(overview.useCases(appId, yesterday).getFirst().averageMs()).isEqualTo(2000);
        assertThat(overview.answeredBy(appId, yesterday)).singleElement()
                .satisfies(total -> assertThat(total.provider()).isEqualTo("OLLAMA"));
        assertThat(overview.savedAnswers(appId, yesterday)).isEqualTo(1);
    }

    @Test
    void readsThePromptsOfOneApp() {
        UUID useCase = UUID.randomUUID();
        UUID prompt = UUID.randomUUID();
        database.sql("INSERT INTO use_case (id, application_id, use_case_key) VALUES (:id, :app, 'greet')")
                .param("id", useCase).param("app", appId).update();
        database.sql("INSERT INTO prompt_version (id, use_case_id, version, user_template) VALUES (:id, :useCase, 1, 'Hi')")
                .param("id", prompt).param("useCase", useCase).update();
        database.sql("""
                INSERT INTO use_case_config (use_case_id, prompt_version_id, provider, model, max_tokens, is_active)
                VALUES (:useCase, :prompt, 'ANTHROPIC', 'big-model', 100, true)
                """).param("useCase", useCase).param("prompt", prompt).update();

        assertThat(setups.findAll(appId)).singleElement()
                .satisfies(setup -> assertThat(setup.useCase()).isEqualTo("greet"))
                .matches(PromptSetup::active);
    }

    @Test
    void changesTheBudgetOnlyWhenItIsStillTheOldOne() {
        assertThat(apps.changeBudget(appId, new BigDecimal("5"), new BigDecimal("10"))).isEqualTo(1);
        assertThat(apps.changeBudget(appId, new BigDecimal("5"), new BigDecimal("8"))).isZero();
    }

    private ExecutionLog call() {
        return new ExecutionLog(appId, "greet");
    }
}
