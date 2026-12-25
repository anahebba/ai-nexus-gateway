package com.ainexus.nexusgateway.config;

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
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;

/** Who may call which address. People log in to the console, and apps use their key. */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    @Order(1)
    public SecurityFilterChain peopleInTheConsole(HttpSecurity http) throws Exception {
        return http
                .securityMatcher("/v1/console/**")
                .authorizeHttpRequests(rules -> rules.anyRequest().authenticated())
                .formLogin(login -> login
                        .loginProcessingUrl("/v1/console/login")
                        .usernameParameter("email")
                        .successHandler((request, response, person) -> response.setStatus(204))
                        .failureHandler((request, response, problem) -> {
                            response.setStatus(401);
                            response.setContentType("application/json");
                            response.getWriter().write(
                                    "{\"code\":\"LOGIN_FAILED\",\"message\":\"Email or password is wrong\"}");
                        }))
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
                                "/usage.html", "/actuator/health/**", "/error").permitAll()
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
