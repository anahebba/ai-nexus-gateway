package com.ainexus.nexusgateway.service;

import com.ainexus.nexusgateway.exception.NexusException;
import com.ainexus.nexusgateway.repository.UseCaseConfigRepository;
import com.ainexus.nexusgateway.repository.UseCaseConfigRepository.Ids;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class AdminService {

    private final String adminKey;
    private final UseCaseConfigRepository configs;
    private final SetupService setups;
    private final TransactionTemplate transaction;

    public AdminService(@Value("${nexus.admin-key}") String adminKey,
                        UseCaseConfigRepository configs, SetupService setups,
                        TransactionTemplate transaction) {
        this.adminKey = adminKey;
        this.configs = configs;
        this.setups = setups;
        this.transaction = transaction;
    }

    public void activate(String key, String application, String useCaseKey, int version) {
        checkAdmin(key);

        Ids ids = configs.findIds(application, useCaseKey, version)
                .orElseThrow(() -> new NexusException(404, "SETUP_NOT_FOUND",
                        "No setup for " + useCaseKey + " version " + version));

        // 1. CHANGE the cupboard: both updates happen, or neither does
        transaction.executeWithoutResult(status -> {
            configs.switchOff(ids.getUseCaseId());
            configs.switchOn(ids.getConfigId());
        });

        // 2. CLEAR the wall, only after the change is saved
        setups.forget(ids.getApplicationId(), useCaseKey);
    }

    private void checkAdmin(String key) {
        boolean valid = key != null && !adminKey.isBlank() && MessageDigest.isEqual(
                key.getBytes(StandardCharsets.UTF_8), adminKey.getBytes(StandardCharsets.UTF_8));
        if (!valid) {
            throw new NexusException(401, "INVALID_ADMIN_KEY", "Admin key is not valid");
        }
    }
}