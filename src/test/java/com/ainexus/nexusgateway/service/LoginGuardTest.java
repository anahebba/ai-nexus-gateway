package com.ainexus.nexusgateway.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.mock.web.MockHttpServletRequest;

/** Tests when the login is locked. Redis is a pretend one here. */
class LoginGuardTest {

    private static final String EMAIL_KEY = "login-tries:10.0.0.1:ANANYA@EXAMPLE.COM";
    private static final String ADDRESS_KEY = "login-tries:10.0.0.1";

    private final StringRedisTemplate redis = mock(StringRedisTemplate.class);
    @SuppressWarnings("unchecked")
    private final ValueOperations<String, String> values = mock(ValueOperations.class);
    private final LoginGuard guard = new LoginGuard(redis, 5, 20, 15, "");

    @BeforeEach
    void setUp() {
        when(redis.opsForValue()).thenReturn(values);
        when(values.increment(ADDRESS_KEY)).thenReturn(1L);
    }

    @Test
    void theFifthTryIsStillAllowed() {
        when(values.increment(EMAIL_KEY)).thenReturn(5L);

        assertThat(guard.mayTry(login("ananya@example.com"))).isTrue();
        verify(redis).expire(EMAIL_KEY, Duration.ofMinutes(15));
    }

    @Test
    void theSixthTryIsRefusedAndDoesNotMakeTheWaitLonger() {
        when(values.increment(EMAIL_KEY)).thenReturn(6L);

        assertThat(guard.mayTry(login("ananya@example.com"))).isFalse();
        verify(redis, never()).expire(EMAIL_KEY, Duration.ofMinutes(15));
    }

    @Test
    void oneAddressCannotTryManyEmails() {
        when(values.increment("login-tries:10.0.0.1:RAVI@EXAMPLE.COM")).thenReturn(1L);
        when(values.increment(ADDRESS_KEY)).thenReturn(21L);

        assertThat(guard.mayTry(login("ravi@example.com"))).isFalse();
    }

    @Test
    void capitalsAndSpacesDoNotGiveNewTries() {
        when(values.increment(EMAIL_KEY)).thenReturn(6L);

        assertThat(guard.mayTry(login(" ANANYA@example.com "))).isFalse();
    }

    @Test
    void aSuccessForgetsTheWrongTries() {
        guard.recordSuccess(login("ananya@example.com"));

        verify(redis).delete(EMAIL_KEY);
        verify(values).decrement(ADDRESS_KEY);
    }

    @Test
    void usesTheAddressFromTheHeaderOnline() {
        LoginGuard online = new LoginGuard(redis, 5, 20, 15, "CF-Connecting-IP");
        MockHttpServletRequest login = login("ananya@example.com");
        login.addHeader("CF-Connecting-IP", "203.0.113.7");
        when(values.increment("login-tries:203.0.113.7:ANANYA@EXAMPLE.COM")).thenReturn(6L);

        assertThat(online.mayTry(login)).isFalse();
    }

    private MockHttpServletRequest login(String email) {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/v1/console/login");
        request.setRemoteAddr("10.0.0.1");
        request.setParameter("email", email);
        return request;
    }
}
