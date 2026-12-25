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

/** Tells Kafka that an AI call happened. A Kafka problem must never break the call itself. */
@Service
public class AiCallEventSender {

    private static final Logger log = LoggerFactory.getLogger(AiCallEventSender.class);

    private final KafkaTemplate<String, String> kafka;
    private final JsonMapper json;
    private final boolean enabled;

    public AiCallEventSender(KafkaTemplate<String, String> kafka, JsonMapper json,
                             @Value("${nexus.events.enabled}") boolean enabled) {
        this.kafka = kafka;
        this.json = json;
        this.enabled = enabled;
    }

    public void send(ExecutionLog call) {
        if (!enabled) {
            return;
        }
        try {
            String message = json.writeValueAsString(AiCallEvent.from(call));
            kafka.send(KafkaTopicConfig.AI_CALL_EVENTS, call.getApplicationId().toString(), message)
                    .whenComplete((result, error) -> {
                        if (error != null) {
                            log.warn("Kafka did not accept the event: {}", error.getMessage());
                        }
                    });
        } catch (RuntimeException e) {
            log.warn("Could not send the event to Kafka: {}", e.getMessage());
        }
    }
}
