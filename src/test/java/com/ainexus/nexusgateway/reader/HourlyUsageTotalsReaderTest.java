package com.ainexus.nexusgateway.reader;

import static org.assertj.core.api.Assertions.assertThat;

import com.ainexus.nexusgateway.dto.AiCallEvent;
import com.ainexus.nexusgateway.repository.HourlyUsageTotalRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

/** Uses the real database. @Transactional removes the test rows afterwards. */
@SpringBootTest
@Transactional
class HourlyUsageTotalsReaderTest {

    private static final Instant NINE_TWENTY_IN_INDIA = Instant.parse("2026-12-25T03:50:00Z");

    @Autowired private HourlyUsageTotalRepository totals;
    @Autowired private TransactionTemplate transaction;
    @Autowired private JsonMapper json;
    @Autowired private JdbcClient database;

    private final UUID appId = UUID.randomUUID();
    private HourlyUsageTotalsReader reader;

    @BeforeEach
    void setUp() {
        reader = new HourlyUsageTotalsReader(totals, transaction, json, ZoneId.of("Asia/Kolkata"));
    }

    @Test
    void addsCallsOfTheSameHourTogether() {
        reader.countOneCall(message(UUID.randomUUID(), "SUCCESS", new BigDecimal("0.000200")));
        reader.countOneCall(message(UUID.randomUUID(), "FAILED", null));

        Total total = readTheOnlyTotal();
        assertThat(total.hourStart()).isEqualTo("2026-12-25 09:00");
        assertThat(total.calls()).isEqualTo(2);
        assertThat(total.failedCalls()).isEqualTo(1);
        assertThat(total.costUsd()).isEqualByComparingTo("0.000200");
    }

    @Test
    void countsARepeatedEventOnlyOnce() {
        String message = message(UUID.randomUUID(), "SUCCESS", new BigDecimal("0.000200"));

        reader.countOneCall(message);
        reader.countOneCall(message);

        assertThat(readTheOnlyTotal().calls()).isEqualTo(1);
    }

    private String message(UUID eventId, String status, BigDecimal costUsd) {
        return json.writeValueAsString(new AiCallEvent(eventId, appId, "insights.country_pay", 1,
                "FAKE", "fake-model", 126, 324, costUsd, 2376L, status, null, NINE_TWENTY_IN_INDIA));
    }

    private Total readTheOnlyTotal() {
        return database.sql("""
                SELECT to_char(hour_start AT TIME ZONE 'Asia/Kolkata', 'YYYY-MM-DD HH24:MI') AS hour_start,
                       calls, failed_calls, cost_usd
                FROM hourly_usage_total WHERE application_id = :appId
                """)
                .param("appId", appId)
                .query(Total.class)
                .single();
    }

    record Total(String hourStart, long calls, long failedCalls, BigDecimal costUsd) {}
}
