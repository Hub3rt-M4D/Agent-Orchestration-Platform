package com.flabs.execution_service.proxy;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "vault-service", url = "${vault-service.url:}")
public interface VaultProxy {

    @GetMapping("/secrets/{key}")
    SecretValue reveal(@PathVariable String key);

    record SecretValue(String key, String value) {
    }
}
