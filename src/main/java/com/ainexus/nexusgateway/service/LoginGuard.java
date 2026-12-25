package com.ainexus.nexusgateway.service;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

/** Stops somebody who tries many passwords. It counts in Redis, so every copy of Nexus sees it. */
@Service
public class LoginGuard {

    private final StringRedisTemplate redis;
    private final int maxTriesForEmail;
    private final int maxTriesForAddress;
    private final Duration wait;
    private final String addressHeader;

    public LoginGuard(StringRedisTemplate redis,
                      @Value("${nexus.login.max-tries-for-email}") int maxTriesForEmail,
                      @Value("${nexus.login.max-tries-for-address}") int maxTriesForAddress,
                      @Value("${nexus.login.wait-minutes}") long waitMinutes,
                      @Value("${nexus.login.address-header}") String addressHeader) {
        this.redis = redis;
        this.maxTriesForEmail = maxTriesForEmail;
        this.maxTriesForAddress = maxTriesForAddress;
        this.wait = Duration.ofMinutes(waitMinutes);
        this.addressHeader = addressHeader;
    }

    // Counts before the password is checked, so tries that arrive together cannot slip through
    public boolean mayTry(HttpServletRequest login) {
        return countTry(emailKey(login), maxTriesForEmail)
                && countTry(addressKey(login), maxTriesForAddress);
    }

    public void recordSuccess(HttpServletRequest login) {
        redis.delete(emailKey(login));
        // Only this one try is taken back, so a stranger's own account cannot reset the count
        redis.opsForValue().decrement(addressKey(login));
    }

    public long waitMinutes() { return wait.toMinutes(); }

    private boolean countTry(String redisKey, int maxTries) {
        Long tries = redis.opsForValue().increment(redisKey);
        if (tries == null || tries > maxTries) {
            return false;
        }
        redis.expire(redisKey, wait);
        return true;
    }

    private String emailKey(HttpServletRequest login) {
        String email = login.getParameter("email");
        // Capitals and spaces must not give new tries
        String sameForAll = email == null ? "" : email.trim().toUpperCase(Locale.ROOT);
        return "login-tries:" + address(login) + ":" + sameForAll;
    }

    private String addressKey(HttpServletRequest login) {
        return "login-tries:" + address(login);
    }

    // Online, the real address comes in a header. On the laptop there is no such header
    private String address(HttpServletRequest login) {
        String fromHeader = addressHeader.isBlank() ? null : login.getHeader(addressHeader);
        return fromHeader == null ? login.getRemoteAddr() : fromHeader;
    }
}
