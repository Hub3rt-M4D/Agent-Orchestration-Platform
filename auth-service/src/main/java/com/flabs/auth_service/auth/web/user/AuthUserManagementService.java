package com.flabs.auth_service.auth.web.user;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.flabs.auth_service.auth.persistence.entity.AuthUserEntity;
import com.flabs.auth_service.auth.persistence.repository.AuthUserRepository;

@Service
public class AuthUserManagementService {

    private static final Logger log = LoggerFactory.getLogger(AuthUserManagementService.class);
    private static final Set<String> ALLOWED_ROLES = Set.of("ROLE_ADMIN", "ROLE_IT", "ROLE_USER");

    private final AuthUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthUserManagementService(AuthUserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public java.util.List<AuthUserResponse> findAll() {
        java.util.List<AuthUserResponse> result = userRepository.findAll(Sort.by("displayName").ascending()).stream()
                .map(AuthUserResponse::fromEntity)
                .toList();
        log.debug("Listando usuarios de autenticacion count={}", result.size());
        return result;
    }

    @Transactional(readOnly = true)
    public AuthUserResponse findById(UUID id) {
        return AuthUserResponse.fromEntity(findEntity(id));
    }

    @Transactional
    public AuthUserResponse createUser(CreateAuthUserRequest request) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            log.warn("Conflicto al crear usuario: email ya registrado email='{}'", email);
            throw new ResponseStatusException(HttpStatus.CONFLICT, "User already exists");
        }
        String password = requireText(request.password(), "password");

        AuthUserEntity user = new AuthUserEntity();
        user.setEmail(email);
        applyEditableFields(user, request.displayName(), request.role(), request.department(), request.authorities(), request.active());
        user.setPasswordHash(passwordEncoder.encode(password));

        AuthUserEntity saved = userRepository.save(user);
        log.info("Usuario de autenticacion creado id={} email='{}' role={}", saved.getId(), email, saved.getRoleCode());
        return AuthUserResponse.fromEntity(saved);
    }

    @Transactional
    public AuthUserResponse updateUser(UUID id, UpdateAuthUserRequest request) {
        AuthUserEntity user = findEntity(id);
        String email = normalizeEmail(request.email());
        if (!user.getEmail().equalsIgnoreCase(email) && userRepository.existsByEmailIgnoreCase(email)) {
            log.warn("Conflicto al actualizar usuario: email ya registrado id={} email='{}'", id, email);
            throw new ResponseStatusException(HttpStatus.CONFLICT, "User already exists");
        }

        user.setEmail(email);
        applyEditableFields(user, request.displayName(), request.role(), request.department(), request.authorities(), request.active());
        boolean passwordChanged = request.password() != null && !request.password().isBlank();
        if (passwordChanged) {
            user.setPasswordHash(passwordEncoder.encode(request.password()));
        }

        AuthUserResponse response = AuthUserResponse.fromEntity(userRepository.save(user));
        log.info("Usuario de autenticacion actualizado id={} email='{}' passwordChanged={}", id, email, passwordChanged);
        return response;
    }

    @Transactional
    public void setActive(UUID id, boolean active) {
        AuthUserEntity user = findEntity(id);
        boolean previous = user.isActive();
        user.setActive(active);
        userRepository.save(user);
        log.info("Estado de usuario cambiado id={} email='{}' {} -> {}", id, user.getEmail(), previous, active);
    }

    @Transactional
    public void deleteUser(UUID id) {
        AuthUserEntity user = findEntity(id);
        log.info("Usuario de autenticacion eliminado id={} email='{}'", id, user.getEmail());
        userRepository.delete(user);
    }

    private AuthUserEntity findEntity(UUID id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private void applyEditableFields(
            AuthUserEntity user,
            String displayName,
            String role,
            String department,
            Set<String> authorities,
            Boolean active) {
        user.setDisplayName(requireText(displayName, "displayName"));
        user.setRoleCode(normalizeRole(role));
        user.setDepartmentCode(normalizeDepartment(department));
        user.setAuthorityCodes(normalizeAuthorities(authorities));
        user.setActive(active == null || active);
    }

    private String normalizeEmail(String email) {
        String normalized = requireText(email, "email").toLowerCase(Locale.ROOT);
        if (!normalized.contains("@")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid email");
        }
        return normalized;
    }

    private String normalizeRole(String role) {
        String normalized = requireText(role, "role").toUpperCase(Locale.ROOT);
        if (!ALLOWED_ROLES.contains(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid role");
        }
        return normalized;
    }

    private String normalizeDepartment(String department) {
        if (department == null || department.isBlank()) {
            return null;
        }
        return department.trim().toUpperCase(Locale.ROOT);
    }

    private Set<String> normalizeAuthorities(Set<String> authorities) {
        LinkedHashSet<String> normalized = new LinkedHashSet<>();
        if (authorities == null) {
            return normalized;
        }
        for (String authority : authorities) {
            if (authority != null && !authority.isBlank()) {
                normalized.add(authority.trim().toLowerCase(Locale.ROOT));
            }
        }
        return normalized;
    }

    private String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " is required");
        }
        return value.trim();
    }
}
