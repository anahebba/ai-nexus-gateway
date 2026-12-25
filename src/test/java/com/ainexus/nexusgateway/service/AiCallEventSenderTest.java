package com.ainexus.nexusgateway.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ainexus.nexusgateway.dto.AiCallEvent;
import com.ainexus.nexusgateway.entity.ExecutionLog;
import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaTemplate;
import tools.jackson.databind.json.JsonMapper;

/** Tests the message that is sent after a call. Kafka is a pretend one here. */
class AiCallEventSenderTest {

    private final UUID appId = UUID.randomUUID();
    private final ExecutionLog call = new ExecutionLog(appId, "insights.country_pay");
    private final JsonMapper json = JsonMapper.builder().build();
    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, String> kafka = mock(KafkaTemplate.class);
    private final ExecutionLogger executionLogger = mock(ExecutionLogger.class);

    @BeforeEach
    void setUp() {
        call.setup(1, "FAKE", "fake-model");
        call.success(58, 509, new BigDecimal("0.000260"), 3594);
    }

    @Test
    void sendsOneMessageAboutTheCall() {
        when(kafka.send(anyString(), anyString(), anyString())).thenReturn(new CompletableFuture<>());

        new AiCallEventSender(kafka, json, executionLogger, true).send(call);

        verify(executionLogger, never()).save(call);
        ArgumentCaptor<String> message = ArgumentCaptor.forClass(String.class);
        verify(kafka).send(eq("ai-call-events"), eq(appId.toString()), message.capture());
        AiCallEvent event = json.readValue(message.getValue(), AiCallEvent.class);
        assertThat(event.eventId()).isEqualTo(call.getId());
        assertThat(event.useCaseKey()).isEqualTo("insights.country_pay");
        assertThat(event.status()).isEqualTo("SUCCESS");
        assertThat(event.costUsd()).isEqualByComparingTo("0.000260");
    }

    @Test
    void savesTheRowDirectlyWhenKafkaIsDown() {
        when(kafka.send(anyString(), anyString(), anyString())).thenThrow(new KafkaException("down"));

        new AiCallEventSender(kafka, json, executionLogger, true).send(call);

        verify(executionLogger).save(call);
    }

    @Test
    void savesTheRowDirectlyWhenKafkaRefusesItLater() {
        when(kafka.send(anyString(), anyString(), anyString()))
                .thenReturn(CompletableFuture.failedFuture(new KafkaException("timed out")));

        new AiCallEventSender(kafka, json, executionLogger, true).send(call);

        verify(executionLogger).save(call);
    }

    @Test
    void savesTheRowDirectlyWhenEventsAreSwitchedOff() {
        new AiCallEventSender(kafka, json, executionLogger, false).send(call);

        verifyNoInteractions(kafka);
        verify(executionLogger).save(call);
    }
}
