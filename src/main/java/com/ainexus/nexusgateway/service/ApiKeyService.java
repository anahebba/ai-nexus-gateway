package com.ainexus.nexusgateway.service;

import com.ainexus.nexusgateway.entity.ApiKey;
import com.ainexus.nexusgateway.entity.Application;
import com.ainexus.nexusgateway.exception.NexusException;
import com.ainexus.nexusgateway.repository.ApiKeyRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import org.springframework.stereotype.Service;

@Service
public class ApiKeyService {

    private final ApiKeyRepository repository;

    public ApiKeyService(ApiKeyRepository repository) {
        this.repository = repository;
    }

    public Application authenticate(String rawKey) {
        if (rawKey == null || rawKey.isBlank()) {
            throw new NexusException(401, "INVALID_API_KEY", "API key is missing");
        }
        return repository.findActive(sha256(rawKey))
                .map(ApiKey::getApplication)
                .orElseThrow(() -> new NexusException(
                        401, "INVALID_API_KEY", "API key is not valid"));
    }

    private String sha256(String value) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}