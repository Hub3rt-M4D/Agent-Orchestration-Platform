package com.flabs.vault_service.secret;

public record SecretValueResponse(
        String key,
        String value) {
}
