package com.ainexus.nexusgateway.service;

import com.ainexus.nexusgateway.entity.Application;
import com.ainexus.nexusgateway.entity.ConsoleUser;
import com.ainexus.nexusgateway.exception.NexusException;
import com.ainexus.nexusgateway.repository.AuditEventRepository;
import com.ainexus.nexusgateway.repository.ConsoleUserAppRepository;
import com.ainexus.nexusgateway.repository.ConsoleUserRepository;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** An admin adds people and decides which apps they see. Every change is saved with its audit record. */
@Service
public class ConsoleUserAdminService {

    private static final Set<String> ROLES = Set.of("ADMIN", "DEVELOPER", "VIEWER");
    private static final int SHORTEST_PASSWORD = 12;
    // BCrypt cannot use more than 72 bytes
    private static final int LONGEST_PASSWORD_BYTES = 72;

    private final ConsoleAccess access;
    private final ConsoleUserRepository users;
    private final ConsoleUserAppRepository userApps;
    private final AuditEventRepository auditEvents;
    private final PasswordEncoder passwordEncoder;
    private final TransactionTemplate transaction;

    public ConsoleUserAdminService(ConsoleAccess access, ConsoleUserRepository users,
                                   ConsoleUserAppRepository userApps, AuditEventRepository auditEvents,
                                   PasswordEncoder passwordEncoder, TransactionTemplate transaction) {
        this.access = access;
        this.users = users;
        this.userApps = userApps;
        this.auditEvents = auditEvents;
        this.passwordEncoder = passwordEncoder;
        this.transaction = transaction;
    }

    public void addPerson(String adminEmail, String email, String role, String startPassword) {
        access.onlyAdmin(adminEmail);
        check(email != null && email.contains("@") && email.length() <= 254, "The email is not valid");
        check(role != null && ROLES.contains(role), "The role must be ADMIN, DEVELOPER or VIEWER");
        check(startPassword != null && startPassword.length() >= SHORTEST_PASSWORD
                        && startPassword.getBytes(StandardCharsets.UTF_8).length <= LONGEST_PASSWORD_BYTES,
                "The password needs 12 to 72 characters");
        if (users.findByEmailIgnoreCase(email.strip()).isPresent()) {
            throw new NexusException(409, "PERSON_EXISTS", "This person is already there");
        }
        ConsoleUser person = new ConsoleUser(email.strip(), passwordEncoder.encode(startPassword), role);
        transaction.executeWithoutResult(status -> {
            users.save(person);
            auditEvents.save(adminEmail, "PERSON_ADDED", null, person.getEmail(), null, role);
        });
    }

    public void giveApp(String adminEmail, String email, String appName) {
        access.onlyAdmin(adminEmail);
        ConsoleUser person = find(email);
        Application app = access.appOf(adminEmail, appName);
        transaction.executeWithoutResult(status -> {
            if (userApps.give(person.getId(), app.getId())) {
                auditEvents.save(adminEmail, "APP_GIVEN", appName, person.getEmail(), "no access", "access");
            }
        });
    }

    public void takeApp(String adminEmail, String email, String appName) {
        access.onlyAdmin(adminEmail);
        ConsoleUser person = find(email);
        Application app = access.appOf(adminEmail, appName);
        transaction.executeWithoutResult(status -> {
            if (userApps.take(person.getId(), app.getId())) {
                auditEvents.save(adminEmail, "APP_TAKEN", appName, person.getEmail(), "access", "no access");
            }
        });
    }

    public void switchOff(String adminEmail, String email) {
        access.onlyAdmin(adminEmail);
        ConsoleUser person = find(email);
        // Otherwise the last admin could lock everybody out
        check(!person.getEmail().equalsIgnoreCase(adminEmail), "You cannot switch yourself off");
        transaction.executeWithoutResult(status -> {
            person.switchOff();
            users.save(person);
            auditEvents.save(adminEmail, "PERSON_SWITCHED_OFF", null, person.getEmail(), "active", "off");
        });
    }

    private ConsoleUser find(String email) {
        return users.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new NexusException(404, "PERSON_NOT_FOUND", "There is no such person"));
    }

    private void check(boolean allRight, String message) {
        if (!allRight) {
            throw new NexusException(400, "NOT_VALID", message);
        }
    }
}
