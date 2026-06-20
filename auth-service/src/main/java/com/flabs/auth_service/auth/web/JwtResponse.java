package com.flabs.auth_service.auth.web;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record JwtResponse(
        String token,
        String refreshToken,
        Instant expiresAt,
        long expiresInSeconds,
        Instant refreshExpiresAt,
        long refreshExpiresInSeconds,
        UUID userId,
        String email,
        String displayName,
        String role,
        String department,
        List<String> authorities) {
}
