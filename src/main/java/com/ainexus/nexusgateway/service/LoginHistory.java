package com.ainexus.nexusgateway.service;

import com.ainexus.nexusgateway.repository.LoginEventRepository;
import jakarta.servlet.http.HttpServletRequest;
import java.time.OffsetDateTime;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

/** Remembers every login and every failed try for the security team. The password is never saved. */
@Service
public class LoginHistory {

    private static final Logger log = LoggerFactory.getLogger(LoginHistory.class);
    private static final int KEEP_DAYS = 90;
    private static final int LONGEST_EMAIL = 254;
    private static final int LONGEST_ADDRESS = 64;

    private final LoginEventRepository events;
    private final LoginGuard loginGuard;

    public LoginHistory(LoginEventRepository events, LoginGuard loginGuard) {
        this.events = events;
        this.loginGuard = loginGuard;
    }

    public void loggedIn(HttpServletRequest login) {
        quietly(() -> {
            events.save(email(login), address(login), "LOGGED_IN");
            events.deleteBefore(OffsetDateTime.now().minusDays(KEEP_DAYS));
        });
    }

    public void wrongPassword(HttpServletRequest login) {
        quietly(() -> events.save(email(login), address(login), "WRONG_PASSWORD"));
    }

    public void locked(HttpServletRequest login) {
        quietly(() -> events.saveLockOnce(email(login), address(login),
                OffsetDateTime.now().minusMinutes(loginGuard.waitMinutes())));
    }

    // The history is a helper, so a problem here must not stop a login
    private void quietly(Runnable save) {
        try {
            save.run();
        } catch (DataAccessException e) {
            log.warn("Could not save the login history: {}", e.getMessage());
        }
    }

    private String email(HttpServletRequest login) {
        String email = login.getParameter("email");
        return shorten(email == null ? "" : email.trim().toLowerCase(Locale.ROOT), LONGEST_EMAIL);
    }

    private String address(HttpServletRequest login) {
        return shorten(loginGuard.address(login), LONGEST_ADDRESS);
    }

    private String shorten(String text, int longest) {
        return text.length() <= longest ? text : text.substring(0, longest);
    }
}
