package com.ainexus.nexusgateway.config;

import com.ainexus.nexusgateway.service.LoginGuard;
import com.ainexus.nexusgateway.service.LoginHistory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;

/** Who may call which address. People log in to the console, and apps use their key. */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final String LOGIN_URL = "/v1/console/login";

    @Bean
    @Order(1)
    public SecurityFilterChain peopleInTheConsole(HttpSecurity http, LoginGuard loginGuard,
                                                  LoginHistory history) throws Exception {
        return http
                .securityMatcher("/v1/console/**")
                .authorizeHttpRequests(rules -> rules.anyRequest().authenticated())
                .formLogin(login -> login
                        .loginProcessingUrl(LOGIN_URL)
                        .usernameParameter("email")
                        .successHandler((request, response, person) -> {
                            loginGuard.recordSuccess(request);
                            history.loggedIn(request);
                            response.setStatus(204);
                        })
                        .failureHandler((request, response, problem) -> {
                            history.wrongPassword(request);
                            response.setStatus(401);
                            response.setContentType("application/json");
                            response.getWriter().write(
                                    "{\"code\":\"LOGIN_FAILED\",\"message\":\"Email or password is wrong\"}");
                        }))
                .addFilterBefore(new LoginGuardFilter(loginGuard, history, LOGIN_URL),
                        UsernamePasswordAuthenticationFilter.class)
                .logout(logout -> logout
                        .logoutUrl("/v1/console/logout")
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .csrf(csrf -> csrf.spa())
                .build();
    }

    @Bean
    @Order(2)
    public SecurityFilterChain appsAndEverythingElse(HttpSecurity http) throws Exception {
        return http
                .authorizeHttpRequests(rules -> rules
                        // These check a key themselves, or show nothing private
                        .requestMatchers("/v1/use-cases/**", "/v1/usage", "/v1/admin/**",
                                "/usage.html", "/", "/console", "/console/**",
                                "/actuator/health/**", "/error").permitAll()
                        .anyRequest().denyAll())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // No cookies here, so another website has nothing to misuse
                .csrf(csrf -> csrf.disable())
                .build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
