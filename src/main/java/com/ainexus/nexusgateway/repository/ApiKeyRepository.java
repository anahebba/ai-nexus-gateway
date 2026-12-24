package com.ainexus.nexusgateway.repository;

import com.ainexus.nexusgateway.entity.ApiKey;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ApiKeyRepository extends JpaRepository<ApiKey, UUID> {

    @Query("""
        select k from ApiKey k join fetch k.application a
        where k.keyHash = :keyHash and k.status = 'ACTIVE' and a.status = 'ACTIVE'
        """)
    Optional<ApiKey> findActive(String keyHash);
}