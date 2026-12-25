package com.ainexus.nexusgateway.service;

import com.ainexus.nexusgateway.dto.PromptSetup;
import com.ainexus.nexusgateway.entity.Application;
import com.ainexus.nexusgateway.exception.NexusException;
import com.ainexus.nexusgateway.repository.ApplicationRepository;
import com.ainexus.nexusgateway.repository.AuditEventRepository;
import com.ainexus.nexusgateway.repository.PromptSetupRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Prompts and budget of one app, changed by a person in the console. */
@Service
public class ConsoleAppSettingsService {

    private static final BigDecimal HIGHEST_BUDGET = new BigDecimal("1000");

    private final ConsoleAccess access;
    private final PromptSetupRepository setups;
    private final PromptVersionAdminService prompts;
    private final ApplicationRepository apps;
    private final AuditEventRepository auditEvents;
    private final TransactionTemplate transaction;

    public ConsoleAppSettingsService(ConsoleAccess access, PromptSetupRepository setups,
                                     PromptVersionAdminService prompts, ApplicationRepository apps,
                                     AuditEventRepository auditEvents, TransactionTemplate transaction) {
        this.access = access;
        this.setups = setups;
        this.prompts = prompts;
        this.apps = apps;
        this.auditEvents = auditEvents;
        this.transaction = transaction;
    }

    public List<PromptSetup> promptsOf(String email, String appName) {
        return setups.findAll(access.appOf(email, appName).getId());
    }

    public void switchPrompt(String email, String appName, String useCaseKey, int version) {
        access.notReader(email);
        access.appOf(email, appName);
        prompts.switchVersion(email, appName, useCaseKey, version);
    }

    /** oldBudget is what the person saw. If somebody else changed it since then, nothing is saved. */
    public void changeBudget(String email, String appName, BigDecimal oldBudget, BigDecimal newBudget) {
        access.onlyAdmin(email);
        Application app = access.appOf(email, appName);
        if (oldBudget == null || newBudget == null || newBudget.signum() < 0
                || newBudget.compareTo(HIGHEST_BUDGET) > 0 || newBudget.stripTrailingZeros().scale() > 2) {
            throw new NexusException(400, "NOT_VALID", "The budget must be from 0 to 1000 dollars, with whole cents");
        }
        transaction.executeWithoutResult(status -> {
            if (apps.changeBudget(app.getId(), oldBudget, newBudget) == 0) {
                throw new NexusException(409, "CHANGED_BY_SOMEBODY",
                        "Somebody else has just changed this budget. Please look again");
            }
            auditEvents.save(email, "BUDGET_CHANGED", appName, "monthly budget",
                    inDollars(oldBudget), inDollars(newBudget));
        });
    }

    private String inDollars(BigDecimal amount) {
        BigDecimal cleaned = amount.stripTrailingZeros();
        return "$" + (cleaned.scale() < 2 ? cleaned.setScale(2) : cleaned).toPlainString();
    }
}
