package com.flabs.admin_service.access.persistence.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.flabs.admin_service.access.persistence.entity.RoleEntity;

public interface RoleRepository extends JpaRepository<RoleEntity, UUID> {

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, UUID id);
}
