package com.flabs.admin_service.access.persistence.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.flabs.admin_service.access.persistence.entity.UserDepartmentEntity;
import com.flabs.admin_service.access.persistence.entity.UserDepartmentId;

public interface UserDepartmentRepository extends JpaRepository<UserDepartmentEntity, UserDepartmentId> {

    List<UserDepartmentEntity> findByIdUserId(UUID userId);

    List<UserDepartmentEntity> findByIdDepartmentId(UUID departmentId);
}
