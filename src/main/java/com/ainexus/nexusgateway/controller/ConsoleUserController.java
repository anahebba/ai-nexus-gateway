package com.ainexus.nexusgateway.controller;

import com.ainexus.nexusgateway.entity.ConsoleUser;
import com.ainexus.nexusgateway.service.ConsoleAccess;
import com.ainexus.nexusgateway.service.OwnPasswordService;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Tells the console who is logged in, and lets them change their password. */
@RestController
public class ConsoleUserController {

    public record LoggedInUser(String email, String role) {}
    public record PasswordChange(String currentPassword, String newPassword) {}

    private final ConsoleAccess access;
    private final OwnPasswordService passwords;

    public ConsoleUserController(ConsoleAccess access, OwnPasswordService passwords) {
        this.access = access;
        this.passwords = passwords;
    }

    @GetMapping("/v1/console/me")
    public LoggedInUser me(Principal loggedIn) {
        ConsoleUser person = access.activePerson(loggedIn.getName());
        return new LoggedInUser(person.getEmail(), person.getRole());
    }

    @PostMapping("/v1/console/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(Principal loggedIn, @RequestBody PasswordChange change) {
        passwords.change(loggedIn.getName(), change.currentPassword(), change.newPassword());
    }
}
