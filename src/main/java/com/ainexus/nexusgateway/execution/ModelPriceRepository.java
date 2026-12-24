package com.ainexus.nexusgateway.execution;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ModelPriceRepository extends JpaRepository<ModelPrice, UUID> {
    Optional<ModelPrice> findFirstByProviderAndModelAndValidFromLessThanEqualOrderByValidFromDesc(
            String provider, String model, Instant now);
}