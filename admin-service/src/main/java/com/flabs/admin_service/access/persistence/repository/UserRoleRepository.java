package com.flabs.admin_service.access.persistence.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.flabs.admin_service.access.persistence.entity.UserRoleEntity;
import com.flabs.admin_service.access.persistence.entity.UserRoleId;

public interface UserRoleRepository extends JpaRepository<UserRoleEntity, UserRoleId> {

    List<UserRoleEntity> findByIdUserId(UUID userId);

    List<UserRoleEntity> findByIdRoleId(UUID roleId);
}
