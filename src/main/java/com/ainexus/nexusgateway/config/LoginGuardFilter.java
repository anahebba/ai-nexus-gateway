package com.ainexus.nexusgateway.config;

import com.ainexus.nexusgateway.service.LoginGuard;
import com.ainexus.nexusgateway.service.LoginHistory;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpMethod;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

/** Stands in front of the login. After too many tries, the password is not even checked. */
public class LoginGuardFilter extends OncePerRequestFilter {

    private final LoginGuard loginGuard;
    private final LoginHistory history;
    private final RequestMatcher login;

    public LoginGuardFilter(LoginGuard loginGuard, LoginHistory history, String loginUrl) {
        this.loginGuard = loginGuard;
        this.history = history;
        this.login = PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, loginUrl);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain nextFilters) throws ServletException, IOException {
        if (login.matches(request) && !loginGuard.mayTry(request)) {
            history.locked(request);
            response.setStatus(429);
            response.setContentType("application/json");
            response.getWriter().write("{\"code\":\"TOO_MANY_TRIES\",\"message\":\"Too many tries. Please wait "
                    + loginGuard.waitMinutes() + " minutes\"}");
            return;
        }
        nextFilters.doFilter(request, response);
    }
}
