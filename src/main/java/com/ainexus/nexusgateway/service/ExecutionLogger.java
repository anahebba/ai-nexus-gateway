package com.ainexus.nexusgateway.service;

import com.ainexus.nexusgateway.entity.ExecutionLog;
import com.ainexus.nexusgateway.repository.ExecutionLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Saves one row about a call directly. Used only when Kafka cannot take the event. */
@Component
public class ExecutionLogger {

    private static final Logger log = LoggerFactory.getLogger(ExecutionLogger.class);
    private final ExecutionLogRepository repository;

    public ExecutionLogger(ExecutionLogRepository repository) {
        this.repository = repository;
    }

    public void save(ExecutionLog entry) {
        try {
            repository.save(entry);
        } catch (RuntimeException e) {
            // The user already has an answer, so a failed save must not break the call.
            // Only developers see this message
            log.error("Could not save execution log", e);
        }
    }
}
