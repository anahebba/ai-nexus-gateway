package com.ainexus.nexusgateway.service;

import com.ainexus.nexusgateway.exception.NexusException;
import java.nio.charset.StandardCharsets;

/** One rule for every console password. BCrypt cannot use more than 72 bytes. */
final class PasswordRule {

    private PasswordRule() {}

    static void check(String password) {
        if (password == null || password.length() < 12
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new NexusException(400, "NOT_VALID", "The password needs 12 to 72 characters");
        }
    }
}
