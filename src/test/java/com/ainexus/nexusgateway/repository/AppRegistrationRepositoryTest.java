package com.ainexus.nexusgateway.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ainexus.nexusgateway.dto.NewAiJob;
import com.ainexus.nexusgateway.dto.PromptSetup;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/** Registers an app in the real database, from the key to the second prompt. The test rows are not kept. */
@SpringBootTest
@Transactional
class AppRegistrationRepositoryTest {

    @Autowired private AppRegistrationRepository registrations;
    @Autowired private PromptSetupRepository setups;
    @Autowired private LoginEventRepository logins;

    @Test
    void registersAnAppFromStartToEnd() {
        UUID app = UUID.randomUUID();
        assertThat(registrations.addApp(app, "registration-test-app", BigDecimal.ONE)).isTrue();
        assertThat(registrations.addApp(UUID.randomUUID(), "registration-test-app", BigDecimal.ONE)).isFalse();
        registrations.addKey(app, "a".repeat(64));
        registrations.switchOffKeys(app);
        registrations.addKey(app, "b".repeat(64));

        UUID job = registrations.addUseCase(app, "test.letter", null).orElseThrow();
        assertThat(registrations.addUseCase(app, "test.letter", null)).isEmpty();
        UUID first = UUID.randomUUID();
        assertThat(registrations.addPrompt(first, job, null, "One")).isEqualTo(1);
        registrations.addActiveSetup(job, first,
                new NewAiJob("test.letter", null, null, "One", "ANTHROPIC", "big-model", 100, null, null));
        UUID second = UUID.randomUUID();
        assertThat(registrations.addPrompt(second, job, "Be brief.", "Two")).isEqualTo(2);
        assertThat(registrations.addSetupLikeTheActiveOne(job, second)).isTrue();
        registrations.changeBackup(job, "OLLAMA", "small-model");

        List<PromptSetup> found = setups.findAll(app);
        assertThat(found).extracting(PromptSetup::version).containsExactly(2, 1);
        assertThat(found).extracting(PromptSetup::active).containsExactly(false, true);
        assertThat(found).allSatisfy(setup -> assertThat(setup.backupModel()).isEqualTo("small-model"));
        assertThat(registrations.findSummaries(OffsetDateTime.now().minusDays(1)))
                .anySatisfy(summary -> {
                    assertThat(summary.name()).isEqualTo("registration-test-app");
                    assertThat(summary.aiJobs()).isEqualTo(1);
                    assertThat(summary.keyCreatedAt()).isNotNull();
                });
    }

    @Test
    void savesALockOnlyOnce() {
        OffsetDateTime justNow = OffsetDateTime.now().minusMinutes(15);
        logins.saveLockOnce("stranger@example.com", "203.0.113.99", justNow);
        logins.saveLockOnce("stranger@example.com", "203.0.113.99", justNow);

        assertThat(logins.findLatest(100)).filteredOn(event -> event.address().equals("203.0.113.99")).hasSize(1);
        assertThat(logins.findStoppedCalls(justNow)).isNotNull();
    }
}
