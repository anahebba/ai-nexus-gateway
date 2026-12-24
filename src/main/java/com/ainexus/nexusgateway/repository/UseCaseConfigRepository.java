package com.ainexus.nexusgateway.repository;

import com.ainexus.nexusgateway.entity.UseCaseConfig;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

/** Reads the setup of a use case from Postgres, and switches it. */
public interface UseCaseConfigRepository extends JpaRepository<UseCaseConfig, UUID> {

    // The setup that is switched on for this app and use case, with its prompt already loaded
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
    Optional<SetupIds> findIdsForPromptVersion(String applicationName, String useCaseKey, int version);

    // These two run together in one transaction, see PromptVersionAdminService
    @Modifying
    @Query("update UseCaseConfig c set c.active = false where c.useCase.id = :useCaseId")
    void switchOffAllSetups(UUID useCaseId);

    @Modifying
    @Query("update UseCaseConfig c set c.active = true where c.id = :configId")
    void switchOnSetup(UUID configId);

    // Holds only the three ids we need, not whole rows. This is called a projection
    interface SetupIds {
        UUID getConfigId();
        UUID getUseCaseId();
        UUID getApplicationId();
    }
}
