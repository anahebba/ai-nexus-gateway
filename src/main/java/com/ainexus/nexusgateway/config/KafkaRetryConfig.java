package com.ainexus.nexusgateway.config;

import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;
import tools.jackson.core.JacksonException;

/**
 * What a reader does when it cannot handle an event:
 * a problem that will pass, such as Postgres being down: try again every 5 seconds.
 * a problem with the event itself: put it aside in another topic and go on with the next one.
 */
@Configuration
public class KafkaRetryConfig {

    private static final long FIVE_SECONDS = 5_000;

    @Bean
    public DefaultErrorHandler tryAgainOrPutAside(KafkaTemplate<String, String> kafka) {
        DeadLetterPublishingRecoverer putAside = new DeadLetterPublishingRecoverer(kafka,
                (event, error) -> new TopicPartition(KafkaTopicConfig.FAILED_AI_CALL_EVENTS, 0));

        DefaultErrorHandler errorHandler = new DefaultErrorHandler(putAside,
                new FixedBackOff(FIVE_SECONDS, FixedBackOff.UNLIMITED_ATTEMPTS));

        errorHandler.addNotRetryableExceptions(
                JacksonException.class,                  // not valid JSON
                IllegalArgumentException.class,          // no event id
                DataIntegrityViolationException.class);  // Postgres refuses the values
        return errorHandler;
    }
}
