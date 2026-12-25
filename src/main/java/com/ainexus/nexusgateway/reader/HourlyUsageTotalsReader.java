package com.ainexus.nexusgateway.reader;

import com.ainexus.nexusgateway.config.KafkaTopicConfig;
import com.ainexus.nexusgateway.dto.AiCallEvent;
import com.ainexus.nexusgateway.repository.HourlyUsageTotalRepository;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

/** Adds each AI call event to the total of its hour, app and use case. */
@Component
@ConditionalOnProperty(name = "nexus.events.enabled", havingValue = "true")
public class HourlyUsageTotalsReader {

    private final HourlyUsageTotalRepository totals;
    private final TransactionTemplate transaction;
    private final JsonMapper json;
    private final ZoneId timeZone;

    public HourlyUsageTotalsReader(HourlyUsageTotalRepository totals, TransactionTemplate transaction,
                                   JsonMapper json, @Value("${nexus.reports.time-zone}") ZoneId timeZone) {
        this.totals = totals;
        this.transaction = transaction;
        this.json = json;
        this.timeZone = timeZone;
    }

    @KafkaListener(topics = KafkaTopicConfig.AI_CALL_EVENTS, groupId = "hourly-usage-totals")
    public void countOneCall(String message) {
        AiCallEvent event = AiCallEvent.fromJson(message, json);

        // Both writes happen, or neither does. Otherwise a call could be missed or counted twice
        transaction.executeWithoutResult(status -> {
            if (totals.markAsCounted(event.eventId())) {
                addToTotals(event);
            }
        });
    }

    private void addToTotals(AiCallEvent event) {
        OffsetDateTime hourStart = event.createdAt().atZone(timeZone)
                .truncatedTo(ChronoUnit.HOURS).toOffsetDateTime();
        boolean failed = !"SUCCESS".equals(event.status());
        BigDecimal cost = event.costUsd() == null ? BigDecimal.ZERO : event.costUsd();

        totals.addOneCall(hourStart, event.applicationId(), event.useCaseKey(), failed, cost);
    }
}
