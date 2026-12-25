package com.ainexus.nexusgateway.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Tells the console who is logged in. */
@RestController
public class ConsoleUserController {

    public record LoggedInUser(String email, String role) {}

    @GetMapping("/v1/console/me")
    public LoggedInUser me(@AuthenticationPrincipal UserDetails person) {
        // Spring Security writes the role as ROLE_ADMIN
        String role = person.getAuthorities().iterator().next().getAuthority().replaceFirst("^ROLE_", "");
        return new LoggedInUser(person.getUsername(), role);
    }
}
