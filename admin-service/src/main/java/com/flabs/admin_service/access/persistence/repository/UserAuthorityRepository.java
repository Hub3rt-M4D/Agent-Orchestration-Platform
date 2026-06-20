package com.flabs.admin_service.access.persistence.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.flabs.admin_service.access.persistence.entity.UserAuthorityEntity;
import com.flabs.admin_service.access.persistence.entity.UserAuthorityId;

public interface UserAuthorityRepository extends JpaRepository<UserAuthorityEntity, UserAuthorityId> {

    List<UserAuthorityEntity> findByIdUserId(UUID userId);

    List<UserAuthorityEntity> findByIdAuthorityId(UUID authorityId);
}
