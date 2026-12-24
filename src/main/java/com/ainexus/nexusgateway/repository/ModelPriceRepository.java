package com.ainexus.nexusgateway.repository;

import com.ainexus.nexusgateway.entity.ModelPrice;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Finds the price that applies now. */
public interface ModelPriceRepository extends JpaRepository<ModelPrice, UUID> {
    // Spring builds the SQL from this long name:
    // same provider and model, start date already passed, newest first
    Optional<ModelPrice> findFirstByProviderAndModelAndValidFromLessThanEqualOrderByValidFromDesc(
            String provider, String model, Instant now);
}
