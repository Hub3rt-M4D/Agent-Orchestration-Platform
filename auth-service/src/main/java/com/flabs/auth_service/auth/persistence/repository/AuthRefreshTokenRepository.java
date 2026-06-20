package com.flabs.auth_service.auth.persistence.repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.flabs.auth_service.auth.persistence.entity.AuthRefreshTokenEntity;

public interface AuthRefreshTokenRepository extends JpaRepository<AuthRefreshTokenEntity, UUID> {

    Optional<AuthRefreshTokenEntity> findByTokenHash(String tokenHash);

    void deleteByExpiresAtBefore(Instant cutoff);
}
