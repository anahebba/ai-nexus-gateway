package com.ainexus.nexusgateway.service;

import com.ainexus.nexusgateway.entity.ConsoleUser;
import com.ainexus.nexusgateway.exception.NexusException;
import com.ainexus.nexusgateway.repository.AuditEventRepository;
import com.ainexus.nexusgateway.repository.ConsoleUserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Lets a person change their own password, so that not even the admin knows it. */
@Service
public class OwnPasswordService {

    private final ConsoleAccess access;
    private final ConsoleUserRepository users;
    private final AuditEventRepository auditEvents;
    private final PasswordEncoder passwordEncoder;
    private final TransactionTemplate transaction;

    public OwnPasswordService(ConsoleAccess access, ConsoleUserRepository users,
                              AuditEventRepository auditEvents, PasswordEncoder passwordEncoder,
                              TransactionTemplate transaction) {
        this.access = access;
        this.users = users;
        this.auditEvents = auditEvents;
        this.passwordEncoder = passwordEncoder;
        this.transaction = transaction;
    }

    public void change(String email, String currentPassword, String newPassword) {
        ConsoleUser person = access.activePerson(email);
        if (currentPassword == null || !passwordEncoder.matches(currentPassword, person.getPasswordHash())) {
            throw new NexusException(400, "WRONG_PASSWORD", "The current password is wrong");
        }
        PasswordRule.check(newPassword);
        transaction.executeWithoutResult(status -> {
            person.changePassword(passwordEncoder.encode(newPassword));
            users.save(person);
            auditEvents.save(email, "PASSWORD_CHANGED", null, person.getEmail(), null, "changed");
        });
    }
}
