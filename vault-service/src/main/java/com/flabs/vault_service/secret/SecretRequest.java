package com.flabs.vault_service.secret;

import java.util.UUID;

public record SecretRequest(
        String key,
        String value,
        String scope,
        UUID ownerUserId,
        String description) {
}
