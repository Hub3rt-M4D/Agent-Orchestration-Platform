package com.flabs.admin_service.access.persistence.mapper;

import org.springframework.stereotype.Component;

import com.flabs.admin_service.access.domain.Role;
import com.flabs.admin_service.access.persistence.entity.RoleEntity;

@Component
public class RoleEntityMapper {

    public Role toDomain(RoleEntity entity) {
        Role role = new Role();
        role.setId(entity.getId());
        role.setCode(entity.getCode());
        role.setName(entity.getName());
        role.setDescription(entity.getDescription());
        role.setCreatedAt(entity.getCreatedAt());
        role.setUpdatedAt(entity.getUpdatedAt());
        return role;
    }

    public RoleEntity toEntity(Role role) {
        RoleEntity entity = new RoleEntity();
        updateEntity(entity, role);
        return entity;
    }

    public void updateEntity(RoleEntity entity, Role role) {
        entity.setCode(role.getCode());
        entity.setName(role.getName());
        entity.setDescription(role.getDescription());
    }
}
