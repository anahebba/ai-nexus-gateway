package com.ainexus.nexusgateway.service;

import com.ainexus.nexusgateway.config.KafkaTopicConfig;
import com.ainexus.nexusgateway.dto.AiCallEvent;
import com.ainexus.nexusgateway.entity.ExecutionLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

/** Tells Kafka that an AI call happened. If Kafka cannot take it, the row is saved directly. */
@Service
public class AiCallEventSender {

    private static final Logger log = LoggerFactory.getLogger(AiCallEventSender.class);

    private final KafkaTemplate<String, String> kafka;
    private final JsonMapper json;
    private final ExecutionLogger executionLogger;
    private final boolean enabled;

    public AiCallEventSender(KafkaTemplate<String, String> kafka, JsonMapper json,
                             ExecutionLogger executionLogger,
                             @Value("${nexus.events.enabled}") boolean enabled) {
        this.kafka = kafka;
        this.json = json;
        this.executionLogger = executionLogger;
        this.enabled = enabled;
    }

    public void send(ExecutionLog call) {
        if (!enabled) {
            executionLogger.save(call);
            return;
        }
        try {
            String message = json.writeValueAsString(AiCallEvent.from(call));
            kafka.send(KafkaTopicConfig.AI_CALL_EVENTS, call.getApplicationId().toString(), message)
                    .whenComplete((result, error) -> {
                        if (error != null) {
                            saveDirectly(call, error);
                        }
                    });
        } catch (RuntimeException e) {
            saveDirectly(call, e);
        }
    }

    private void saveDirectly(ExecutionLog call, Throwable error) {
        log.warn("Kafka could not take the event, saving it directly: {}", error.getMessage());
        executionLogger.save(call);
    }
}
