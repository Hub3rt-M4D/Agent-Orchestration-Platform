package com.flabs.mcp_registry_service.proxy;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "vault-service", url = "${vault-service.url:}")
public interface VaultProxy {

    @GetMapping("/secrets")
    List<SecretResponse> findAll();

    @PostMapping("/secrets")
    SecretResponse upsert(@RequestBody SecretRequest request);

    @GetMapping("/secrets/{key}")
    SecretValue reveal(@PathVariable String key);

    @DeleteMapping("/secrets/{key}")
    void delete(@PathVariable String key);

    record SecretRequest(
            String key,
            String value,
            String scope,
            UUID ownerUserId,
            String description) {
    }

    record SecretResponse(
            UUID id,
            String key,
            String scope,
            UUID ownerUserId,
            String description,
            String maskedValue,
            LocalDateTime createdAt,
            LocalDateTime updatedAt) {
    }

    record SecretValue(String key, String value) {
    }
}
