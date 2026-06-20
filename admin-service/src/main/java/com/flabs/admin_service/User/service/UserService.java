package com.flabs.admin_service.User.service;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.flabs.admin_service.User.domain.User;
import com.flabs.admin_service.User.domain.UserStatus;
import com.flabs.admin_service.User.exceptions.UserConflictException;
import com.flabs.admin_service.User.exceptions.UserNotFoundException;
import com.flabs.admin_service.User.persistence.entity.UserEntity;
import com.flabs.admin_service.User.persistence.mapper.UserEntityMapper;
import com.flabs.admin_service.User.persistence.repository.UserRepository;
import com.flabs.admin_service.User.web.CreateUserRequest;
import com.flabs.admin_service.User.web.UpdateUserRequest;
import com.flabs.admin_service.access.persistence.repository.UserAuthorityRepository;
import com.flabs.admin_service.access.persistence.repository.UserDepartmentRepository;
import com.flabs.admin_service.access.persistence.repository.UserRoleRepository;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;

@Service
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final UserDepartmentRepository userDepartmentRepository;
    private final UserAuthorityRepository userAuthorityRepository;
    private final UserEntityMapper mapper;
    private final Validator validator;

    public UserService(
            UserRepository userRepository,
            UserRoleRepository userRoleRepository,
            UserDepartmentRepository userDepartmentRepository,
            UserAuthorityRepository userAuthorityRepository,
            UserEntityMapper mapper,
            Validator validator) {
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
        this.userDepartmentRepository = userDepartmentRepository;
        this.userAuthorityRepository = userAuthorityRepository;
        this.mapper = mapper;
        this.validator = validator;
    }

    @Transactional
    public User createUser(CreateUserRequest request) {
        User user = toDomain(request);
        validate(user);
        ensureEmailAvailable(user.getEmail());
        UserEntity entity = mapper.toEntity(user);
        entity = userRepository.save(entity);
        log.info("Usuario creado id={} email='{}' status={}", entity.getId(), entity.getEmail(), entity.getStatus());
        return mapper.toDomain(entity);
    }

    @Transactional(readOnly = true)
    public User findById(UUID id) {
        return mapper.toDomain(findEntity(id));
    }

    @Transactional(readOnly = true)
    public List<User> findAll() {
        List<User> result = userRepository.findAll().stream()
                .map(mapper::toDomain)
                .toList();
        log.debug("Listando usuarios count={}", result.size());
        return result;
    }

    @Transactional
    public User updateUser(UUID id, UpdateUserRequest request) {
        UserEntity entity = findEntity(id);
        User updated = toDomain(request);
        validate(updated);
        ensureEmailAvailable(updated.getEmail(), id);
        updated.setCreatedBy(entity.getCreatedBy());
        mapper.updateEntity(entity, updated);
        entity = userRepository.save(entity);
        log.info("Usuario actualizado id={} email='{}'", id, entity.getEmail());
        return mapper.toDomain(entity);
    }

    @Transactional
    public void deleteUser(UUID id) {
        UserEntity entity = findEntity(id);
        log.debug("Eliminando accesos de usuario antes de borrar id={} email='{}'", id, entity.getEmail());
        userAuthorityRepository.deleteAll(userAuthorityRepository.findByIdUserId(id));
        userDepartmentRepository.deleteAll(userDepartmentRepository.findByIdUserId(id));
        userRoleRepository.deleteAll(userRoleRepository.findByIdUserId(id));
        userRepository.delete(entity);
        log.info("Usuario eliminado id={} email='{}'", id, entity.getEmail());
    }

    private UserEntity findEntity(UUID id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
    }

    private void ensureEmailAvailable(String email) {
        if (userRepository.existsByEmailIgnoreCase(email)) {
            log.warn("Conflicto de usuario: email ya registrado email='{}'", email);
            throw new UserConflictException(email);
        }
    }

    private void ensureEmailAvailable(String email, UUID id) {
        if (userRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            log.warn("Conflicto de usuario: email ya registrado en otro usuario email='{}' id={}", email, id);
            throw new UserConflictException(email);
        }
    }

    private User toDomain(CreateUserRequest request) {
        User user = new User();
        user.setEmail(normalizeEmail(request.getEmail()));
        user.setDisplayName(request.getDisplayName());
        user.setStatus(request.getStatus() != null ? request.getStatus() : UserStatus.INVITED);
        user.setCreatedBy(request.getCreatedBy());
        return user;
    }

    private User toDomain(UpdateUserRequest request) {
        User user = new User();
        user.setEmail(normalizeEmail(request.getEmail()));
        user.setDisplayName(request.getDisplayName());
        user.setStatus(request.getStatus() != null ? request.getStatus() : UserStatus.INVITED);
        user.setUpdatedBy(request.getUpdatedBy());
        return user;
    }

    private void validate(User user) {
        var violations = validator.validate(user);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException("User validation failed", violations);
        }
    }

    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
