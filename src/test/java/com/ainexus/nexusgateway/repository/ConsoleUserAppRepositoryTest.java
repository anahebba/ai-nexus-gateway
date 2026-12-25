package com.ainexus.nexusgateway.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.ainexus.nexusgateway.entity.Application;
import com.ainexus.nexusgateway.entity.ConsoleUser;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

/** Uses the real database to check the list of apps. The test rows are not kept. */
@SpringBootTest
@Transactional
class ConsoleUserAppRepositoryTest {

    @Autowired private ConsoleUserAppRepository userApps;
    @Autowired private ConsoleUserRepository users;
    @Autowired private ApplicationRepository apps;
    @Autowired private JdbcClient database;

    @Test
    void anAppCanBeGivenOnceAndTakenAway() {
        UUID person = users.saveAndFlush(new ConsoleUser("test-person@example.com", "hash", "DEVELOPER")).getId();
        UUID app = UUID.randomUUID();
        database.sql("INSERT INTO application (id, name) VALUES (:id, 'app-only-for-this-test')")
                .param("id", app).update();

        assertThat(userApps.give(person, app)).isTrue();
        assertThat(userApps.give(person, app)).isFalse();
        assertThat(apps.findAppsOf(person)).extracting(Application::getName)
                .containsExactly("app-only-for-this-test");

        assertThat(userApps.take(person, app)).isTrue();
        assertThat(apps.findAppsOf(person)).isEmpty();
    }
}
