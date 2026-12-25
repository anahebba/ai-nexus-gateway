package com.ainexus.nexusgateway.repository;

import com.ainexus.nexusgateway.entity.ConsoleUser;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConsoleUserRepository extends JpaRepository<ConsoleUser, UUID> {

    Optional<ConsoleUser> findByEmailIgnoreCase(String email);
}
