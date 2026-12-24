package com.ainexus.nexusgateway.repository;

import com.ainexus.nexusgateway.entity.UseCaseConfig;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface UseCaseConfigRepository extends JpaRepository<UseCaseConfig, UUID> {

    @Query("""
        select c from UseCaseConfig c
        join fetch c.promptVersion
        join c.useCase u
        where u.application.id = :applicationId
          and u.useCaseKey = :useCaseKey
          and c.active = true
        """)
    Optional<UseCaseConfig> findActive(UUID applicationId, String useCaseKey);

    /** Finds the ids needed to switch a use case to one prompt version. */
    @Query("""
        select c.id as configId, u.id as useCaseId, a.id as applicationId
        from UseCaseConfig c
        join c.promptVersion p
        join c.useCase u
        join u.application a
        where a.name = :applicationName
          and u.useCaseKey = :useCaseKey
          and p.version = :version
        """)
    Optional<Ids> findIds(String applicationName, String useCaseKey, int version);

    @Modifying
    @Query("update UseCaseConfig c set c.active = false where c.useCase.id = :useCaseId")
    void switchOff(UUID useCaseId);

    @Modifying
    @Query("update UseCaseConfig c set c.active = true where c.id = :configId")
    void switchOn(UUID configId);

    interface Ids {
        UUID getConfigId();
        UUID getUseCaseId();
        UUID getApplicationId();
    }
}