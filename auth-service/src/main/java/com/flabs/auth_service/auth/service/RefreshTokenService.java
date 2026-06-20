package com.flabs.auth_service.auth.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.flabs.auth_service.auth.persistence.entity.AuthRefreshTokenEntity;
import com.flabs.auth_service.auth.persistence.entity.AuthUserEntity;
import com.flabs.auth_service.auth.persistence.repository.AuthRefreshTokenRepository;
import com.flabs.auth_service.auth.persistence.repository.AuthUserRepository;

@Service
public class RefreshTokenService {

    private final AuthRefreshTokenRepository refreshTokenRepository;
    private final AuthUserRepository userRepository;
    private final SecureRandom secureRandom = new SecureRandom();
    private final long refreshExpirationSeconds;

    public RefreshTokenService(
            AuthRefreshTokenRepository refreshTokenRepository,
            AuthUserRepository userRepository,
            @Value("${app.security.jwt.refresh-expiration-seconds:604800}") long refreshExpirationSeconds) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.userRepository = userRepository;
        this.refreshExpirationSeconds = refreshExpirationSeconds;
    }

    @Transactional
    public IssuedRefreshToken issueForUserId(UUID userId) {
        AuthUserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario no valido"));
        if (!user.isActive()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Usuario inactivo");
        }
        return issue(user, Instant.now());
    }

    @Transactional
    public IssuedRefreshToken rotate(String rawRefreshToken) {
        String token = normalize(rawRefreshToken);
        if (token.isBlank()) {
            throw invalidRefreshToken();
        }

        String hash = hash(token);
        AuthRefreshTokenEntity current = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(this::invalidRefreshToken);
        Instant now = Instant.now();
        if (current.getRevokedAt() != null || !current.getExpiresAt().isAfter(now) || !current.getUser().isActive()) {
            throw invalidRefreshToken();
        }

        IssuedRefreshToken next = issue(current.getUser(), now);
        current.setRevokedAt(now);
        current.setReplacedByHash(hash(next.token()));
        refreshTokenRepository.save(current);
        return next;
    }

    @Transactional
    public void revoke(String rawRefreshToken) {
        String token = normalize(rawRefreshToken);
        if (token.isBlank()) {
            return;
        }
        refreshTokenRepository.findByTokenHash(hash(token)).ifPresent(refreshToken -> {
            if (refreshToken.getRevokedAt() == null) {
                refreshToken.setRevokedAt(Instant.now());
                refreshTokenRepository.save(refreshToken);
            }
        });
    }

    @Transactional
    public void deleteExpiredTokens() {
        refreshTokenRepository.deleteByExpiresAtBefore(Instant.now());
    }

    private IssuedRefreshToken issue(AuthUserEntity user, Instant now) {
        String token = generateToken();
        Instant expiresAt = now.plusSeconds(refreshExpirationSeconds);

        AuthRefreshTokenEntity entity = new AuthRefreshTokenEntity();
        entity.setUser(user);
        entity.setTokenHash(hash(token));
        entity.setIssuedAt(now);
        entity.setExpiresAt(expiresAt);
        refreshTokenRepository.save(entity);

        return new IssuedRefreshToken(user, token, expiresAt, refreshExpirationSeconds);
    }

    private String generateToken() {
        byte[] bytes = new byte[48];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String normalize(String token) {
        return token == null ? "" : token.trim();
    }

    private String hash(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(token.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(hashed);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 no disponible", ex);
        }
    }

    private ResponseStatusException invalidRefreshToken() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token invalido o expirado");
    }

    public record IssuedRefreshToken(
            AuthUserEntity user,
            String token,
            Instant expiresAt,
            long expiresInSeconds) {
    }
}
