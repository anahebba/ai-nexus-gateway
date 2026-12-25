package com.ainexus.nexusgateway.repository;

import com.ainexus.nexusgateway.entity.Application;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ApplicationRepository extends JpaRepository<Application, UUID> {

    List<Application> findAllByOrderByName();

    @Query(value = """
            SELECT a.* FROM application a
            JOIN console_user_app list ON list.application_id = a.id
            WHERE list.console_user_id = :userId
            ORDER BY a.name
            """, nativeQuery = true)
    List<Application> findAppsOf(@Param("userId") UUID userId);

    /** Changes the budget only if it is still the old one. Returns 0 when somebody else was faster. */
    @Modifying
    @Query("""
            update Application a set a.monthlyBudgetUsd = :newBudget
            where a.id = :id and a.monthlyBudgetUsd = :oldBudget
            """)
    int changeBudget(@Param("id") UUID id, @Param("oldBudget") BigDecimal oldBudget,
                     @Param("newBudget") BigDecimal newBudget);
}
