package com.ainexus.nexusgateway.service;

import com.ainexus.nexusgateway.dto.AppSummary;
import com.ainexus.nexusgateway.dto.ModelChoice;
import com.ainexus.nexusgateway.dto.NewAiJob;
import com.ainexus.nexusgateway.entity.Application;
import com.ainexus.nexusgateway.exception.NexusException;
import com.ainexus.nexusgateway.repository.AppRegistrationRepository;
import com.ainexus.nexusgateway.repository.AuditEventRepository;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Lets an admin register an app, replace its key, and add AI jobs and prompts. No SQL needed any more. */
@Service
public class AppRegistrationService {

    private static final Pattern APP_NAME = Pattern.compile("[a-z][a-z0-9-]{2,59}");
    private static final Pattern JOB_NAME = Pattern.compile("[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+");
    private static final BigDecimal HIGHEST_BUDGET = new BigDecimal("1000");
    private static final int LONGEST_PROMPT = 20_000;
    private static final int MOST_TOKENS = 8_000;

    private final ConsoleAccess access;
    private final AppRegistrationRepository registrations;
    private final AuditEventRepository auditEvents;
    private final UseCaseSetupService useCaseSetups;
    private final TransactionTemplate transaction;
    private final SecureRandom random = new SecureRandom();

    public AppRegistrationService(ConsoleAccess access, AppRegistrationRepository registrations,
                                  AuditEventRepository auditEvents, UseCaseSetupService useCaseSetups,
                                  TransactionTemplate transaction) {
        this.access = access;
        this.registrations = registrations;
        this.auditEvents = auditEvents;
        this.useCaseSetups = useCaseSetups;
        this.transaction = transaction;
    }

    public List<AppSummary> allApps(String email) {
        access.onlyAdminOrAuditor(email);
        OffsetDateTime monthStart = YearMonth.now(ZoneOffset.UTC).atDay(1).atStartOfDay().atOffset(ZoneOffset.UTC);
        return registrations.findSummaries(monthStart);
    }

    public List<ModelChoice> models(String email) {
        access.activePerson(email);
        return registrations.findModels();
    }

    /** Returns the key. This is the only moment when anybody can see it, because only its hash is saved. */
    public String register(String admin, String name, BigDecimal budgetUsd) {
        access.onlyAdmin(admin);
        check(name != null && APP_NAME.matcher(name).matches(),
                "The name needs 3 to 60 small letters, numbers or dashes, like leave-app");
        check(budgetUsd != null && budgetUsd.signum() >= 0 && budgetUsd.compareTo(HIGHEST_BUDGET) <= 0,
                "The budget must be from 0 to 1000 dollars");
        UUID appId = UUID.randomUUID();
        String key = newKey();
        transaction.executeWithoutResult(status -> {
            if (!registrations.addApp(appId, name, budgetUsd)) {
                throw new NexusException(409, "APP_EXISTS", "There is an app with this name already");
            }
            registrations.addKey(appId, ApiKeyService.sha256(key));
            auditEvents.save(admin, "APP_REGISTERED", name, name, null, "budget $" + budgetUsd.toPlainString());
        });
        return key;
    }

    /** The old key stops working at once, because every call looks it up in Postgres. */
    public String replaceKey(String admin, String appName) {
        access.onlyAdmin(admin);
        Application app = access.appOf(admin, appName);
        String key = newKey();
        transaction.executeWithoutResult(status -> {
            registrations.switchOffKeys(app.getId());
            registrations.addKey(app.getId(), ApiKeyService.sha256(key));
            // The key itself must never be written down, not even here
            auditEvents.save(admin, "KEY_REPLACED", appName, "application key", "old key", "new key");
        });
        return key;
    }

    public void addAiJob(String admin, String appName, NewAiJob job) {
        access.onlyAdmin(admin);
        Application app = access.appOf(admin, appName);
        check(job.useCase() != null && job.useCase().length() <= 100 && JOB_NAME.matcher(job.useCase()).matches(),
                "The job name needs two parts with a dot, like leave.summary");
        checkPrompt(job.systemPrompt(), job.userPrompt());
        check(job.maxTokens() >= 1 && job.maxTokens() <= MOST_TOKENS, "Use 1 to 8000 tokens");
        checkModel(job.provider(), job.model());
        checkBackup(job.backupProvider(), job.backupModel());
        transaction.executeWithoutResult(status -> {
            UUID useCaseId = registrations.addUseCase(app.getId(), job.useCase(), job.description())
                    .orElseThrow(() -> new NexusException(409, "JOB_EXISTS", "This app has a job with this name already"));
            UUID promptId = UUID.randomUUID();
            registrations.addPrompt(promptId, useCaseId, emptyToNull(job.systemPrompt()), job.userPrompt());
            registrations.addActiveSetup(useCaseId, promptId, job);
            auditEvents.save(admin, "AI_JOB_ADDED", appName, job.useCase(), null, job.model());
        });
    }

    /** Adds the prompt but does not switch it on. That is a second, separate decision. */
    public void addPrompt(String email, String appName, String useCaseKey, String systemPrompt, String userPrompt) {
        access.notReader(email);
        Application app = access.appOf(email, appName);
        checkPrompt(systemPrompt, userPrompt);
        UUID useCaseId = findJob(app, useCaseKey);
        transaction.executeWithoutResult(status -> {
            UUID promptId = UUID.randomUUID();
            int version = registrations.addPrompt(promptId, useCaseId, emptyToNull(systemPrompt), userPrompt);
            if (!registrations.addSetupLikeTheActiveOne(useCaseId, promptId)) {
                throw new NexusException(409, "NO_ACTIVE_SETUP", "This job has no version in use to copy the model from");
            }
            auditEvents.save(email, "PROMPT_ADDED", appName, useCaseKey, null, "version " + version);
        });
    }

    /** backupProvider and backupModel are both null to work without a backup. */
    public void changeBackup(String admin, String appName, String useCaseKey, String backupProvider, String backupModel) {
        access.onlyAdmin(admin);
        Application app = access.appOf(admin, appName);
        checkBackup(backupProvider, backupModel);
        UUID useCaseId = findJob(app, useCaseKey);
        transaction.executeWithoutResult(status -> {
            registrations.changeBackup(useCaseId, backupProvider, backupModel);
            auditEvents.save(admin, "BACKUP_CHANGED", appName, useCaseKey, null,
                    backupModel == null ? "no backup" : backupModel);
        });
        useCaseSetups.removeFromRedis(app.getId(), useCaseKey);
    }

    private UUID findJob(Application app, String useCaseKey) {
        return registrations.findUseCase(app.getId(), useCaseKey)
                .orElseThrow(() -> new NexusException(404, "JOB_NOT_FOUND", "There is no such AI job"));
    }

    private void checkPrompt(String systemPrompt, String userPrompt) {
        check(userPrompt != null && !userPrompt.isBlank() && userPrompt.length() <= LONGEST_PROMPT
                        && (systemPrompt == null || systemPrompt.length() <= LONGEST_PROMPT),
                "The prompt must not be empty, and has at most 20000 characters");
    }

    private void checkModel(String provider, String model) {
        check(registrations.findModels().stream()
                        .anyMatch(one -> one.provider().equals(provider) && one.model().equals(model)),
                "Please choose a model from the list");
    }

    private void checkBackup(String provider, String model) {
        check((provider == null) == (model == null), "A backup needs a provider and a model");
        if (provider != null) {
            checkModel(provider, model);
        }
    }

    private String emptyToNull(String text) {
        return text == null || text.isBlank() ? null : text;
    }

    // 32 random bytes cannot be guessed. The start shows people and scanners that this is a Nexus key
    private String newKey() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return "nx_" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private void check(boolean allRight, String message) {
        if (!allRight) {
            throw new NexusException(400, "NOT_VALID", message);
        }
    }
}
