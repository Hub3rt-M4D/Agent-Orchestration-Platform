package com.flabs.admin_service.access.service;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.flabs.admin_service.access.domain.Authority;
import com.flabs.admin_service.access.exceptions.AuthorityConflictException;
import com.flabs.admin_service.access.exceptions.AuthorityNotFoundException;
import com.flabs.admin_service.access.persistence.entity.AuthorityEntity;
import com.flabs.admin_service.access.persistence.mapper.AuthorityEntityMapper;
import com.flabs.admin_service.access.persistence.repository.AuthorityRepository;
import com.flabs.admin_service.access.persistence.repository.UserAuthorityRepository;
import com.flabs.admin_service.access.web.CreateAuthorityRequest;
import com.flabs.admin_service.access.web.UpdateAuthorityRequest;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;

@Service
public class AuthorityService {

    private static final Logger log = LoggerFactory.getLogger(AuthorityService.class);

    private final AuthorityRepository authorityRepository;
    private final UserAuthorityRepository userAuthorityRepository;
    private final AuthorityEntityMapper mapper;
    private final Validator validator;

    public AuthorityService(
            AuthorityRepository authorityRepository,
            UserAuthorityRepository userAuthorityRepository,
            AuthorityEntityMapper mapper,
            Validator validator) {
        this.authorityRepository = authorityRepository;
        this.userAuthorityRepository = userAuthorityRepository;
        this.mapper = mapper;
        this.validator = validator;
    }

    @Transactional
    public Authority createAuthority(CreateAuthorityRequest request) {
        Authority authority = toDomain(request);
        validate(authority);
        ensureCodeAvailable(authority.getCode());
        AuthorityEntity entity = authorityRepository.save(mapper.toEntity(authority));
        log.info("Autoridad creada id={} code='{}'", entity.getId(), entity.getCode());
        return mapper.toDomain(entity);
    }

    @Transactional(readOnly = true)
    public Authority findById(UUID id) {
        return mapper.toDomain(findEntity(id));
    }

    @Transactional(readOnly = true)
    public List<Authority> findAll() {
        List<Authority> result = authorityRepository.findAll().stream()
                .map(mapper::toDomain)
                .toList();
        log.debug("Listando autoridades count={}", result.size());
        return result;
    }

    @Transactional
    public Authority updateAuthority(UUID id, UpdateAuthorityRequest request) {
        AuthorityEntity entity = findEntity(id);
        Authority updated = toDomain(request);
        validate(updated);
        ensureCodeAvailable(updated.getCode(), id);
        mapper.updateEntity(entity, updated);
        entity = authorityRepository.save(entity);
        log.info("Autoridad actualizada id={} code='{}'", id, entity.getCode());
        return mapper.toDomain(entity);
    }

    @Transactional
    public void deleteAuthority(UUID id) {
        AuthorityEntity entity = findEntity(id);
        log.info("Autoridad eliminada id={} code='{}'", id, entity.getCode());
        userAuthorityRepository.deleteAll(userAuthorityRepository.findByIdAuthorityId(id));
        authorityRepository.delete(entity);
    }

    @Transactional(readOnly = true)
    public AuthorityEntity findEntity(UUID id) {
        return authorityRepository.findById(id)
                .orElseThrow(() -> new AuthorityNotFoundException(id));
    }

    private Authority toDomain(CreateAuthorityRequest request) {
        Authority authority = new Authority();
        authority.setCode(normalizeCode(request.getCode()));
        authority.setName(request.getName());
        authority.setDescription(request.getDescription());
        return authority;
    }

    private void validate(Authority authority) {
        var violations = validator.validate(authority);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException("Authority validation failed", violations);
        }
    }

    private void ensureCodeAvailable(String code) {
        if (authorityRepository.existsByCodeIgnoreCase(code)) {
            log.warn("Conflicto: autoridad ya existe code='{}'", code);
            throw new AuthorityConflictException(code);
        }
    }

    private void ensureCodeAvailable(String code, UUID id) {
        if (authorityRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            log.warn("Conflicto: autoridad ya existe en otro registro code='{}' id={}", code, id);
            throw new AuthorityConflictException(code);
        }
    }

    private String normalizeCode(String code) {
        return code == null ? null : code.trim().toLowerCase(Locale.ROOT);
    }
}
