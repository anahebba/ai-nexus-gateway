package com.ainexus.nexusgateway.service;

import com.ainexus.nexusgateway.entity.ConsoleUser;
import com.ainexus.nexusgateway.repository.ConsoleUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Makes the first admin when Nexus starts and nobody can log in yet. */
@Component
public class FirstAdminCreator implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(FirstAdminCreator.class);
    private static final int SHORTEST_PASSWORD = 12;

    private final ConsoleUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;

    public FirstAdminCreator(ConsoleUserRepository users, PasswordEncoder passwordEncoder,
                             @Value("${nexus.first-admin.email}") String email,
                             @Value("${nexus.first-admin.password}") String password) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (email.isBlank() || password.isBlank() || users.count() > 0) {
            return;
        }
        if (password.length() < SHORTEST_PASSWORD) {
            log.error("The first admin was not made: the password needs at least {} characters", SHORTEST_PASSWORD);
            return;
        }
        users.save(new ConsoleUser(email.strip(), passwordEncoder.encode(password), "ADMIN"));
        log.info("The first admin was made");
    }
}
