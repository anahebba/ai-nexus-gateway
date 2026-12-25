package com.ainexus.nexusgateway.dto;

import java.time.Instant;
import java.util.List;

/** What the security team wants to see: logins, and calls that Nexus stopped. */
public record SecurityReport(List<LoginEvent> logins, List<StoppedCalls> stoppedCalls) {

    // result is LOGGED_IN, WRONG_PASSWORD or LOCKED
    public record LoginEvent(Instant happenedAt, String email, String address, String result) {}

    public record StoppedCalls(String application, String reason, long calls, Instant lastAt) {}
}
