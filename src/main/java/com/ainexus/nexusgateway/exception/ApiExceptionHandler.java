package com.ainexus.nexusgateway.exception;

import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Turns every NexusException into clean JSON, so the controllers need no try/catch. */
@RestControllerAdvice
public class ApiExceptionHandler {

    // The reply looks like {"code": "INVALID_API_KEY", "message": "API key is not valid"}
    @ExceptionHandler(NexusException.class)
    public ResponseEntity<Map<String, String>> handle(NexusException e) {
        return ResponseEntity.status(e.getStatus())
                .body(Map.of("code", e.getCode(), "message", e.getMessage()));
    }
}
