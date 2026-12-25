package com.ainexus.nexusgateway.controller;

import com.ainexus.nexusgateway.dto.AuditEntry;
import com.ainexus.nexusgateway.repository.AuditEventRepository;
import com.ainexus.nexusgateway.service.ConsoleAccess;
import java.security.Principal;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Shows admins and auditors who changed what. */
@RestController
public class ConsoleActivityController {

    private static final int LATEST = 500;

    private final ConsoleAccess access;
    private final AuditEventRepository auditEvents;

    public ConsoleActivityController(ConsoleAccess access, AuditEventRepository auditEvents) {
        this.access = access;
        this.auditEvents = auditEvents;
    }

    @GetMapping("/v1/console/activity")
    public List<AuditEntry> activity(Principal person) {
        access.onlyAdminOrAuditor(person.getName());
        return auditEvents.findLatest(LATEST);
    }
}
