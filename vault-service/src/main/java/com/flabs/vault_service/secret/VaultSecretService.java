package com.flabs.vault_service.secret;

import java.util.List;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.flabs.vault_service.crypto.SecretCipher;

@Service
public class VaultSecretService {

    private static final Logger log = LoggerFactory.getLogger(VaultSecretService.class);

    private final VaultSecretRepository secretRepository;
    private final SecretCipher secretCipher;

    public VaultSecretService(VaultSecretRepository secretRepository, SecretCipher secretCipher) {
        this.secretRepository = secretRepository;
        this.secretCipher = secretCipher;
    }

    @Transactional(readOnly = true)
    public List<SecretResponse> findAll() {
        List<SecretResponse> secrets = secretRepository.findAll(Sort.by("key").ascending()).stream()
                .map(SecretResponse::fromEntity)
                .toList();
        log.debug("Listado de secretos count={}", secrets.size());
        return secrets;
    }

    @Transactional
    public SecretResponse upsert(SecretRequest request) {
        String key = normalizeKey(request.key());
        String value = requireText(request.value(), "value");

        boolean isUpdate = secretRepository.findByKeyIgnoreCase(key).isPresent();
        VaultSecretEntity secret = secretRepository.findByKeyIgnoreCase(key)
                .orElseGet(VaultSecretEntity::new);
        SecretCipher.EncryptedSecret encryptedSecret = secretCipher.encrypt(value);

        secret.setKey(key);
        secret.setEncryptedValue(encryptedSecret.value());
        secret.setNonce(encryptedSecret.nonce());
        secret.setScope(normalizeNullable(request.scope()));
        secret.setOwnerUserId(request.ownerUserId());
        secret.setDescription(normalizeNullable(request.description()));

        SecretResponse response = SecretResponse.fromEntity(secretRepository.save(secret));
        log.info("Secreto {} key='{}' scope={} owner={}",
                isUpdate ? "actualizado" : "creado", key, response.scope(), response.ownerUserId());
        return response;
    }

    @Transactional(readOnly = true)
    public SecretValueResponse reveal(String key) {
        VaultSecretEntity secret = findByKey(key);
        log.info("Secreto revelado key='{}' scope={}", secret.getKey(), secret.getScope());
        return new SecretValueResponse(secret.getKey(), secretCipher.decrypt(secret.getEncryptedValue(), secret.getNonce()));
    }

    @Transactional
    public void delete(String key) {
        VaultSecretEntity secret = findByKey(key);
        secretRepository.delete(secret);
        log.info("Secreto eliminado key='{}' scope={}", secret.getKey(), secret.getScope());
    }

    private VaultSecretEntity findByKey(String key) {
        return secretRepository.findByKeyIgnoreCase(normalizeKey(key))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Secret not found"));
    }

    private String normalizeKey(String key) {
        return requireText(key, "key").toLowerCase(Locale.ROOT);
    }

    private String normalizeNullable(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " is required");
        }
        return value.trim();
    }
}
