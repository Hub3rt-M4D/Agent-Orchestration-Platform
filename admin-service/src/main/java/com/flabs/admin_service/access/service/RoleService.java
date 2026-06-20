package com.flabs.admin_service.access.service;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.flabs.admin_service.access.domain.Role;
import com.flabs.admin_service.access.exceptions.RoleConflictException;
import com.flabs.admin_service.access.exceptions.RoleNotFoundException;
import com.flabs.admin_service.access.persistence.entity.RoleEntity;
import com.flabs.admin_service.access.persistence.mapper.RoleEntityMapper;
import com.flabs.admin_service.access.persistence.repository.RoleRepository;
import com.flabs.admin_service.access.persistence.repository.UserRoleRepository;
import com.flabs.admin_service.access.web.CreateRoleRequest;
import com.flabs.admin_service.access.web.UpdateRoleRequest;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;

@Service
public class RoleService {

    private static final Logger log = LoggerFactory.getLogger(RoleService.class);

    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final RoleEntityMapper mapper;
    private final Validator validator;

    public RoleService(
            RoleRepository roleRepository,
            UserRoleRepository userRoleRepository,
            RoleEntityMapper mapper,
            Validator validator) {
        this.roleRepository = roleRepository;
        this.userRoleRepository = userRoleRepository;
        this.mapper = mapper;
        this.validator = validator;
    }

    @Transactional
    public Role createRole(CreateRoleRequest request) {
        Role role = toDomain(request);
        validate(role);
        ensureCodeAvailable(role.getCode());
        RoleEntity entity = roleRepository.save(mapper.toEntity(role));
        log.info("Rol creado id={} code='{}'", entity.getId(), entity.getCode());
        return mapper.toDomain(entity);
    }

    @Transactional(readOnly = true)
    public Role findById(UUID id) {
        return mapper.toDomain(findEntity(id));
    }

    @Transactional(readOnly = true)
    public List<Role> findAll() {
        List<Role> result = roleRepository.findAll().stream()
                .map(mapper::toDomain)
                .toList();
        log.debug("Listando roles count={}", result.size());
        return result;
    }

    @Transactional
    public Role updateRole(UUID id, UpdateRoleRequest request) {
        RoleEntity entity = findEntity(id);
        Role updated = toDomain(request);
        validate(updated);
        ensureCodeAvailable(updated.getCode(), id);
        mapper.updateEntity(entity, updated);
        entity = roleRepository.save(entity);
        log.info("Rol actualizado id={} code='{}'", id, entity.getCode());
        return mapper.toDomain(entity);
    }

    @Transactional
    public void deleteRole(UUID id) {
        RoleEntity entity = findEntity(id);
        log.info("Rol eliminado id={} code='{}'", id, entity.getCode());
        userRoleRepository.deleteAll(userRoleRepository.findByIdRoleId(id));
        roleRepository.delete(entity);
    }

    @Transactional(readOnly = true)
    public RoleEntity findEntity(UUID id) {
        return roleRepository.findById(id)
                .orElseThrow(() -> new RoleNotFoundException(id));
    }

    private Role toDomain(CreateRoleRequest request) {
        Role role = new Role();
        role.setCode(normalizeCode(request.getCode()));
        role.setName(request.getName());
        role.setDescription(request.getDescription());
        return role;
    }

    private void validate(Role role) {
        var violations = validator.validate(role);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException("Role validation failed", violations);
        }
    }

    private void ensureCodeAvailable(String code) {
        if (roleRepository.existsByCodeIgnoreCase(code)) {
            log.warn("Conflicto: rol ya existe code='{}'", code);
            throw new RoleConflictException(code);
        }
    }

    private void ensureCodeAvailable(String code, UUID id) {
        if (roleRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            log.warn("Conflicto: rol ya existe en otro registro code='{}' id={}", code, id);
            throw new RoleConflictException(code);
        }
    }

    private String normalizeCode(String code) {
        if (code == null) {
            return null;
        }
        String normalized = code.trim().toUpperCase(Locale.ROOT);
        return normalized.startsWith("ROLE_") ? normalized : "ROLE_" + normalized;
    }
}
