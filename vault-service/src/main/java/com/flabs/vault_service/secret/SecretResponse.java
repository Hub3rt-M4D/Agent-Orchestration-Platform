package com.flabs.vault_service.secret;

import java.time.LocalDateTime;
import java.util.UUID;

public record SecretResponse(
        UUID id,
        String key,
        String scope,
        UUID ownerUserId,
        String description,
        String maskedValue,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static SecretResponse fromEntity(VaultSecretEntity secret) {
        return new SecretResponse(
                secret.getId(),
                secret.getKey(),
                secret.getScope(),
                secret.getOwnerUserId(),
                secret.getDescription(),
                "********",
                secret.getCreatedAt(),
                secret.getUpdatedAt());
    }
}
