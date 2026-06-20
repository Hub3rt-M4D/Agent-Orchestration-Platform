package com.flabs.vault_service.secret;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/secrets")
public class VaultSecretController {

    private final VaultSecretService secretService;

    public VaultSecretController(VaultSecretService secretService) {
        this.secretService = secretService;
    }

    @GetMapping
    public ResponseEntity<List<SecretResponse>> findAll() {
        return ResponseEntity.ok(secretService.findAll());
    }

    @PostMapping
    public ResponseEntity<SecretResponse> upsert(@RequestBody SecretRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(secretService.upsert(request));
    }

    @GetMapping("/{key}")
    public ResponseEntity<SecretValueResponse> reveal(@PathVariable String key) {
        return ResponseEntity.ok(secretService.reveal(key));
    }

    @DeleteMapping("/{key}")
    public ResponseEntity<Void> delete(@PathVariable String key) {
        secretService.delete(key);
        return ResponseEntity.noContent().build();
    }
}
