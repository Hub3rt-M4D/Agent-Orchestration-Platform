package com.flabs.vault_service.secret;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface VaultSecretRepository extends JpaRepository<VaultSecretEntity, UUID> {

    Optional<VaultSecretEntity> findByKeyIgnoreCase(String key);

    boolean existsByKeyIgnoreCase(String key);

    void deleteByKeyIgnoreCase(String key);
}
