package com.flabs.admin_service.access.service;

import java.util.List;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.flabs.admin_service.access.persistence.entity.AuthorityEntity;
import com.flabs.admin_service.access.persistence.entity.DepartmentEntity;
import com.flabs.admin_service.access.persistence.entity.RoleEntity;
import com.flabs.admin_service.access.persistence.repository.AuthorityRepository;
import com.flabs.admin_service.access.persistence.repository.DepartmentRepository;
import com.flabs.admin_service.access.persistence.repository.RoleRepository;

@Component
@ConditionalOnProperty(name = "app.access.seed.enabled", havingValue = "true", matchIfMissing = true)
public class AccessCatalogSeeder implements ApplicationRunner {

    private static final List<RoleSeed> ROLES = List.of(
            new RoleSeed("ROLE_USER", "User", "Can access the workflow creation and execution view"),
            new RoleSeed("ROLE_IT", "IT", "Can access support and workflow schema views"),
            new RoleSeed("ROLE_ADMIN", "Administrator", "Can access administration, logs and monitoring views"));

    private static final List<AuthoritySeed> AUTHORITIES = List.of(
            new AuthoritySeed("workflow:create", "Create workflow", "Allows creating workflows"),
            new AuthoritySeed("workflow:read", "Read workflow", "Allows viewing workflows"),
            new AuthoritySeed("workflow:update", "Update workflow", "Allows editing workflows"),
            new AuthoritySeed("workflow:execute", "Execute workflow", "Allows running workflows"),
            new AuthoritySeed("workflow:schema:read", "Read workflow schema", "Allows viewing workflow schema definitions"),
            new AuthoritySeed("workflow:schema:create", "Create workflow schema", "Allows creating workflow schemas"),
            new AuthoritySeed("workflow:schema:update", "Update workflow schema", "Allows editing workflow schemas"),
            new AuthoritySeed("support:read", "Read support context", "Allows viewing support information"),
            new AuthoritySeed("support:assist", "Assist users", "Allows supporting end users"),
            new AuthoritySeed("users:read", "Read users", "Allows listing and viewing users"),
            new AuthoritySeed("users:create", "Create users", "Allows creating users"),
            new AuthoritySeed("users:update", "Update users", "Allows updating users"),
            new AuthoritySeed("users:disable", "Disable users", "Allows disabling users"),
            new AuthoritySeed("logs:read", "Read logs", "Allows viewing audit and platform logs"),
            new AuthoritySeed("monitoring:read", "Read monitoring", "Allows viewing monitoring and health information"));

    private static final List<DepartmentSeed> DEPARTMENTS = List.of(
            new DepartmentSeed("DERECHO", "Derecho", "Legal department"),
            new DepartmentSeed("CONTADURIA", "Contaduria", "Accounting department"),
            new DepartmentSeed("OPERACIONES", "Operaciones", "Operations department"));

    private final RoleRepository roleRepository;
    private final AuthorityRepository authorityRepository;
    private final DepartmentRepository departmentRepository;

    public AccessCatalogSeeder(
            RoleRepository roleRepository,
            AuthorityRepository authorityRepository,
            DepartmentRepository departmentRepository) {
        this.roleRepository = roleRepository;
        this.authorityRepository = authorityRepository;
        this.departmentRepository = departmentRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        ROLES.stream()
                .filter(seed -> !roleRepository.existsByCodeIgnoreCase(seed.code()))
                .map(RoleSeed::toEntity)
                .forEach(roleRepository::save);
        AUTHORITIES.stream()
                .filter(seed -> !authorityRepository.existsByCodeIgnoreCase(seed.code()))
                .map(AuthoritySeed::toEntity)
                .forEach(authorityRepository::save);
        DEPARTMENTS.stream()
                .filter(seed -> !departmentRepository.existsByCodeIgnoreCase(seed.code()))
                .map(DepartmentSeed::toEntity)
                .forEach(departmentRepository::save);
    }

    private record RoleSeed(String code, String name, String description) {
        RoleEntity toEntity() {
            RoleEntity entity = new RoleEntity();
            entity.setCode(code);
            entity.setName(name);
            entity.setDescription(description);
            return entity;
        }
    }

    private record AuthoritySeed(String code, String name, String description) {
        AuthorityEntity toEntity() {
            AuthorityEntity entity = new AuthorityEntity();
            entity.setCode(code);
            entity.setName(name);
            entity.setDescription(description);
            return entity;
        }
    }

    private record DepartmentSeed(String code, String name, String description) {
        DepartmentEntity toEntity() {
            DepartmentEntity entity = new DepartmentEntity();
            entity.setCode(code);
            entity.setName(name);
            entity.setDescription(description);
            return entity;
        }
    }
}
