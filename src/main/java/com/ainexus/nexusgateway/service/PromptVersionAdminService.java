package com.ainexus.nexusgateway.service;

import com.ainexus.nexusgateway.exception.NexusException;
import com.ainexus.nexusgateway.repository.AuditEventRepository;
import com.ainexus.nexusgateway.repository.UseCaseConfigRepository;
import com.ainexus.nexusgateway.repository.UseCaseConfigRepository.SetupIds;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Switches a use case to another prompt version. It changes Postgres and then removes the old copy
 * from Redis. Both happen here, so nobody can forget the second step.
 */
@Service
public class PromptVersionAdminService {

    private final String adminKey;
    private final UseCaseConfigRepository configs;
    private final AuditEventRepository auditEvents;
    private final UseCaseSetupService useCaseSetups;
    private final TransactionTemplate transaction;

    public PromptVersionAdminService(@Value("${nexus.admin-key}") String adminKey,
                        UseCaseConfigRepository configs, AuditEventRepository auditEvents,
                        UseCaseSetupService useCaseSetups, TransactionTemplate transaction) {
        this.adminKey = adminKey;
        this.configs = configs;
        this.auditEvents = auditEvents;
        this.useCaseSetups = useCaseSetups;
        this.transaction = transaction;
    }

    public void activatePromptVersion(String key, String application, String useCaseKey, int version) {
        // An app's own key is not enough here
        checkAdmin(key);
        switchVersion(null, application, useCaseKey, version);
    }

    /** For the console, where we know the person. Check first that they may do this. */
    public void switchVersion(String changedBy, String application, String useCaseKey, int version) {
        SetupIds setupIds = configs.findIdsForPromptVersion(application, useCaseKey, version)
                .orElseThrow(() -> new NexusException(404, "SETUP_NOT_FOUND",
                        "No setup for " + useCaseKey + " version " + version));

        // 1. Change Postgres. In a transaction, the switch and its audit record both happen, or neither does
        transaction.executeWithoutResult(status -> {
            String oldVersion = configs.findActive(setupIds.getApplicationId(), useCaseKey)
                    .map(config -> String.valueOf(config.getPromptVersion().getVersion()))
                    .orElse(null);
            configs.switchOffAllSetups(setupIds.getUseCaseId());
            configs.switchOnSetup(setupIds.getConfigId());
            auditEvents.save(changedBy, "PROMPT_VERSION_SWITCHED", application, useCaseKey,
                    oldVersion, String.valueOf(version));
        });

        // 2. Remove the old copy from Redis, only after the change is saved
        useCaseSetups.removeFromRedis(setupIds.getApplicationId(), useCaseKey);
    }

    private void checkAdmin(String key) {
        // When no admin key is set, nobody gets in.
        // isEqual always takes the same time, so an attacker learns nothing from the speed
        boolean valid = key != null && !adminKey.isBlank() && MessageDigest.isEqual(
                key.getBytes(StandardCharsets.UTF_8), adminKey.getBytes(StandardCharsets.UTF_8));
        if (!valid) {
            throw new NexusException(401, "INVALID_ADMIN_KEY", "Admin key is not valid");
        }
    }
}
