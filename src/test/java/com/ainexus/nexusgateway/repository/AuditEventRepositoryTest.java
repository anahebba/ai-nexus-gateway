package com.ainexus.nexusgateway.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

/** Uses the real database, because Postgres itself protects the audit records. The test row is not kept. */
@SpringBootTest
@Transactional
class AuditEventRepositoryTest {

    @Autowired private AuditEventRepository auditEvents;
    @Autowired private JdbcClient database;

    @BeforeEach
    void addOneRecord() {
        auditEvents.save("ananya@example.com", "PROMPT_VERSION_SWITCHED", "salary-app", "insights.test", null, "3");
    }

    @Test
    void showsWhoMadeTheChange() {
        assertThat(auditEvents.findLatest(100))
                .anySatisfy(entry -> assertThat(entry.changedItem()).isEqualTo("insights.test"))
                .anySatisfy(entry -> assertThat(entry.changedBy()).isEqualTo("ananya@example.com"));
    }

    @Test
    void aRecordCannotBeChanged() {
        assertThatThrownBy(() -> database.sql("UPDATE audit_event SET new_value = '4'").update())
                .hasMessageContaining("Audit records cannot be changed or deleted");
    }

    @Test
    void aRecordCannotBeDeleted() {
        assertThatThrownBy(() -> database.sql("DELETE FROM audit_event").update())
                .hasMessageContaining("Audit records cannot be changed or deleted");
    }
}
