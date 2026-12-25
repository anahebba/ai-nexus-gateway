package com.ainexus.nexusgateway.service;

import com.ainexus.nexusgateway.dto.SecurityReport;
import com.ainexus.nexusgateway.repository.LoginEventRepository;
import java.time.OffsetDateTime;
import org.springframework.stereotype.Service;

/** Collects the security page. Only admins and auditors may see it. */
@Service
public class SecurityReportService {

    private static final int LATEST_LOGINS = 100;
    private static final int DAYS = 7;

    private final ConsoleAccess access;
    private final LoginEventRepository events;

    public SecurityReportService(ConsoleAccess access, LoginEventRepository events) {
        this.access = access;
        this.events = events;
    }

    public SecurityReport reportFor(String email) {
        access.onlyAdminOrAuditor(email);
        return new SecurityReport(events.findLatest(LATEST_LOGINS),
                events.findStoppedCalls(OffsetDateTime.now().minusDays(DAYS)));
    }
}
