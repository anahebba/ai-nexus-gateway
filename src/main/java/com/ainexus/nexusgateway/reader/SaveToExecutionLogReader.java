package com.ainexus.nexusgateway.reader;

import com.ainexus.nexusgateway.config.KafkaTopicConfig;
import com.ainexus.nexusgateway.dto.AiCallEvent;
import com.ainexus.nexusgateway.entity.ExecutionLog;
import com.ainexus.nexusgateway.repository.ExecutionLogRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Takes each AI call event from Kafka and saves it as one row in execution_log. */
@Component
@ConditionalOnProperty(name = "nexus.events.enabled", havingValue = "true")
public class SaveToExecutionLogReader {

    private final ExecutionLogRepository executionLogs;
    private final JsonMapper json;

    public SaveToExecutionLogReader(ExecutionLogRepository executionLogs, JsonMapper json) {
        this.executionLogs = executionLogs;
        this.json = json;
    }

    // No try and catch here: KafkaRetryConfig decides whether to try again or put the event aside
    @KafkaListener(topics = KafkaTopicConfig.AI_CALL_EVENTS, groupId = "save-to-execution-log")
    public void saveOneCall(String message) {
        AiCallEvent event = json.readValue(message, AiCallEvent.class);
        if (event == null || event.eventId() == null) {
            throw new IllegalArgumentException("The event has no id");
        }
        executionLogs.save(new ExecutionLog(event));
    }
}
