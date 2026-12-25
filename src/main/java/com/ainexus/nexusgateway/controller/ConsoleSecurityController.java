package com.ainexus.nexusgateway.controller;

import com.ainexus.nexusgateway.dto.SecurityReport;
import com.ainexus.nexusgateway.service.SecurityReportService;
import java.security.Principal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Shows logins and stopped calls to admins and auditors. */
@RestController
public class ConsoleSecurityController {

    private final SecurityReportService service;

    public ConsoleSecurityController(SecurityReportService service) {
        this.service = service;
    }

    @GetMapping("/v1/console/security")
    public SecurityReport security(Principal person) {
        return service.reportFor(person.getName());
    }
}
