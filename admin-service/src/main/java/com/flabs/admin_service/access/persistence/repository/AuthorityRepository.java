package com.flabs.admin_service.access.persistence.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.flabs.admin_service.access.persistence.entity.AuthorityEntity;

public interface AuthorityRepository extends JpaRepository<AuthorityEntity, UUID> {

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, UUID id);
}
