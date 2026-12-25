package com.ainexus.nexusgateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;
import tools.jackson.core.JacksonException;

/** What a reader does when it cannot handle an event. */
@Configuration
public class KafkaRetryConfig {

    private static final long FIVE_SECONDS = 5_000;

    @Bean
    public DefaultErrorHandler tryAgainEveryFiveSeconds() {
        DefaultErrorHandler errorHandler = new DefaultErrorHandler(
                new FixedBackOff(FIVE_SECONDS, FixedBackOff.UNLIMITED_ATTEMPTS));
        // A message that is not valid JSON will never work, so skip it and only log it
        errorHandler.addNotRetryableExceptions(JacksonException.class);
        return errorHandler;
    }
}
