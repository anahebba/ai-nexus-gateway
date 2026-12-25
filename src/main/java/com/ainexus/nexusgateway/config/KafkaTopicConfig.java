package com.ainexus.nexusgateway.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/** Creates our Kafka topics when Nexus starts, if they are not there yet. */
@Configuration
@ConditionalOnProperty(name = "nexus.events.enabled", havingValue = "true")
public class KafkaTopicConfig {

    public static final String AI_CALL_EVENTS = "ai-call-events";
    // Events that can never be saved. A person looks at them later
    public static final String FAILED_AI_CALL_EVENTS = "ai-call-events-failed";

    @Bean
    public NewTopic aiCallEventsTopic() {
        return TopicBuilder.name(AI_CALL_EVENTS).partitions(1).replicas(1).build();
    }

    @Bean
    public NewTopic failedAiCallEventsTopic() {
        return TopicBuilder.name(FAILED_AI_CALL_EVENTS).partitions(1).replicas(1).build();
    }
}
