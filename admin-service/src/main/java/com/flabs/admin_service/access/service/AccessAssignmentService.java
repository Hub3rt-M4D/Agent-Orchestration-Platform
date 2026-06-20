package com.flabs.admin_service.access.service;

import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.flabs.admin_service.User.exceptions.UserNotFoundException;
import com.flabs.admin_service.User.persistence.entity.UserEntity;
import com.flabs.admin_service.User.persistence.repository.UserRepository;
import com.flabs.admin_service.access.domain.Authority;
import com.flabs.admin_service.access.domain.Department;
import com.flabs.admin_service.access.domain.Role;
import com.flabs.admin_service.access.persistence.entity.AuthorityEntity;
import com.flabs.admin_service.access.persistence.entity.DepartmentEntity;
import com.flabs.admin_service.access.persistence.entity.RoleEntity;
import com.flabs.admin_service.access.persistence.entity.UserAuthorityEntity;
import com.flabs.admin_service.access.persistence.entity.UserAuthorityId;
import com.flabs.admin_service.access.persistence.entity.UserDepartmentEntity;
import com.flabs.admin_service.access.persistence.entity.UserDepartmentId;
import com.flabs.admin_service.access.persistence.entity.UserRoleEntity;
import com.flabs.admin_service.access.persistence.entity.UserRoleId;
import com.flabs.admin_service.access.persistence.mapper.AuthorityEntityMapper;
import com.flabs.admin_service.access.persistence.mapper.DepartmentEntityMapper;
import com.flabs.admin_service.access.persistence.mapper.RoleEntityMapper;
import com.flabs.admin_service.access.persistence.repository.UserAuthorityRepository;
import com.flabs.admin_service.access.persistence.repository.UserDepartmentRepository;
import com.flabs.admin_service.access.persistence.repository.UserRoleRepository;
import com.flabs.admin_service.access.web.AssignAccessRequest;

@Service
public class AccessAssignmentService {

    private static final Logger log = LoggerFactory.getLogger(AccessAssignmentService.class);

    private final UserRepository userRepository;
    private final RoleService roleService;
    private final AuthorityService authorityService;
    private final DepartmentService departmentService;
    private final UserRoleRepository userRoleRepository;
    private final UserAuthorityRepository userAuthorityRepository;
    private final UserDepartmentRepository userDepartmentRepository;
    private final RoleEntityMapper roleMapper;
    private final AuthorityEntityMapper authorityMapper;
    private final DepartmentEntityMapper departmentMapper;

    public AccessAssignmentService(
            UserRepository userRepository,
            RoleService roleService,
            AuthorityService authorityService,
            DepartmentService departmentService,
            UserRoleRepository userRoleRepository,
            UserAuthorityRepository userAuthorityRepository,
            UserDepartmentRepository userDepartmentRepository,
            RoleEntityMapper roleMapper,
            AuthorityEntityMapper authorityMapper,
            DepartmentEntityMapper departmentMapper) {
        this.userRepository = userRepository;
        this.roleService = roleService;
        this.authorityService = authorityService;
        this.departmentService = departmentService;
        this.userRoleRepository = userRoleRepository;
        this.userAuthorityRepository = userAuthorityRepository;
        this.userDepartmentRepository = userDepartmentRepository;
        this.roleMapper = roleMapper;
        this.authorityMapper = authorityMapper;
        this.departmentMapper = departmentMapper;
    }

    @Transactional
    public Role assignRoleToUser(UUID userId, UUID roleId, AssignAccessRequest request) {
        UserEntity user = findUser(userId);
        RoleEntity role = roleService.findEntity(roleId);
        UserRoleId id = new UserRoleId(userId, roleId);
        List<UserRoleEntity> existingRoles = userRoleRepository.findByIdUserId(userId);
        List<UserRoleEntity> rolesToRemove = existingRoles.stream()
                .filter(existing -> !existing.getId().getRoleId().equals(roleId))
                .toList();
        if (!rolesToRemove.isEmpty()) {
            log.debug("Removiendo roles anteriores userId={} count={}", userId, rolesToRemove.size());
        }
        userRoleRepository.deleteAll(rolesToRemove);
        userRoleRepository.flush();

        if (!userRoleRepository.existsById(id)) {
            UserRoleEntity entity = new UserRoleEntity();
            entity.setId(id);
            entity.setUser(user);
            entity.setRole(role);
            entity.setAssignedBy(request != null ? request.getAssignedBy() : null);
            userRoleRepository.save(entity);
        }

        log.info("Rol asignado a usuario userId={} roleId={} code='{}'", userId, roleId, role.getCode());
        return roleMapper.toDomain(role);
    }

    @Transactional(readOnly = true)
    public List<Role> findUserRoles(UUID userId) {
        findUser(userId);
        return userRoleRepository.findByIdUserId(userId).stream()
                .map(UserRoleEntity::getRole)
                .map(roleMapper::toDomain)
                .toList();
    }

    @Transactional
    public void removeRoleFromUser(UUID userId, UUID roleId) {
        findUser(userId);
        roleService.findEntity(roleId);
        userRoleRepository.deleteById(new UserRoleId(userId, roleId));
        log.info("Rol removido de usuario userId={} roleId={}", userId, roleId);
    }

    @Transactional
    public Authority assignAuthorityToUser(UUID userId, UUID authorityId, AssignAccessRequest request) {
        UserEntity user = findUser(userId);
        AuthorityEntity authority = authorityService.findEntity(authorityId);
        UserAuthorityId id = new UserAuthorityId(userId, authorityId);

        UserAuthorityEntity entity = userAuthorityRepository.findById(id)
                .orElseGet(() -> {
                    UserAuthorityEntity created = new UserAuthorityEntity();
                    created.setId(id);
                    created.setUser(user);
                    created.setAuthority(authority);
                    return created;
                });

        entity.setAssignedBy(request != null ? request.getAssignedBy() : null);
        entity.setExpiresAt(request != null ? request.getExpiresAt() : null);
        userAuthorityRepository.save(entity);

        log.info("Autoridad asignada a usuario userId={} authorityId={} code='{}'", userId, authorityId, authority.getCode());
        return authorityMapper.toDomain(authority);
    }

    @Transactional(readOnly = true)
    public List<Authority> findUserAuthorities(UUID userId) {
        findUser(userId);
        return userAuthorityRepository.findByIdUserId(userId).stream()
                .map(UserAuthorityEntity::getAuthority)
                .map(authorityMapper::toDomain)
                .toList();
    }

    @Transactional
    public void removeAuthorityFromUser(UUID userId, UUID authorityId) {
        findUser(userId);
        authorityService.findEntity(authorityId);
        userAuthorityRepository.deleteById(new UserAuthorityId(userId, authorityId));
        log.info("Autoridad removida de usuario userId={} authorityId={}", userId, authorityId);
    }

    @Transactional
    public Department assignDepartmentToUser(UUID userId, UUID departmentId, AssignAccessRequest request) {
        UserEntity user = findUser(userId);
        DepartmentEntity department = departmentService.findEntity(departmentId);
        UserDepartmentId id = new UserDepartmentId(userId, departmentId);
        List<UserDepartmentEntity> existingDepartments = userDepartmentRepository.findByIdUserId(userId);
        List<UserDepartmentEntity> departmentsToRemove = existingDepartments.stream()
                .filter(existing -> !existing.getId().getDepartmentId().equals(departmentId))
                .toList();
        userDepartmentRepository.deleteAll(departmentsToRemove);
        userDepartmentRepository.flush();

        if (!userDepartmentRepository.existsById(id)) {
            UserDepartmentEntity entity = new UserDepartmentEntity();
            entity.setId(id);
            entity.setUser(user);
            entity.setDepartment(department);
            entity.setAssignedBy(request != null ? request.getAssignedBy() : null);
            userDepartmentRepository.save(entity);
        }

        log.info("Departamento asignado a usuario userId={} departmentId={} code='{}'", userId, departmentId, department.getCode());
        return departmentMapper.toDomain(department);
    }

    @Transactional(readOnly = true)
    public List<Department> findUserDepartments(UUID userId) {
        findUser(userId);
        return userDepartmentRepository.findByIdUserId(userId).stream()
                .map(UserDepartmentEntity::getDepartment)
                .map(departmentMapper::toDomain)
                .toList();
    }

    @Transactional
    public void removeDepartmentFromUser(UUID userId, UUID departmentId) {
        findUser(userId);
        departmentService.findEntity(departmentId);
        userDepartmentRepository.deleteById(new UserDepartmentId(userId, departmentId));
        log.info("Departamento removido de usuario userId={} departmentId={}", userId, departmentId);
    }

    private UserEntity findUser(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
    }
}
