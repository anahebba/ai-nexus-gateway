package com.ainexus.nexusgateway.controller;

import com.ainexus.nexusgateway.entity.ConsoleUser;
import com.ainexus.nexusgateway.service.ConsoleAccess;
import java.security.Principal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Tells the console who is logged in. */
@RestController
public class ConsoleUserController {

    public record LoggedInUser(String email, String role) {}

    private final ConsoleAccess access;

    public ConsoleUserController(ConsoleAccess access) {
        this.access = access;
    }

    @GetMapping("/v1/console/me")
    public LoggedInUser me(Principal loggedIn) {
        ConsoleUser person = access.activePerson(loggedIn.getName());
        return new LoggedInUser(person.getEmail(), person.getRole());
    }
}
