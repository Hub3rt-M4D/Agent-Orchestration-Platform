package com.flabs.admin_service.User.persistence.mapper;

import org.springframework.stereotype.Component;

import com.flabs.admin_service.User.domain.User;
import com.flabs.admin_service.User.domain.UserStatus;
import com.flabs.admin_service.User.persistence.entity.UserEntity;

@Component
public class UserEntityMapper {

    public User toDomain(UserEntity entity) {
        User user = new User();
        user.setId(entity.getId());
        user.setEmail(entity.getEmail());
        user.setDisplayName(entity.getDisplayName());
        user.setStatus(UserStatus.valueOf(entity.getStatus()));
        user.setCreatedBy(entity.getCreatedBy());
        user.setUpdatedBy(entity.getUpdatedBy());
        user.setCreatedAt(entity.getCreatedAt());
        user.setUpdatedAt(entity.getUpdatedAt());
        return user;
    }

    public UserEntity toEntity(User user) {
        UserEntity entity = new UserEntity();
        updateEntity(entity, user);
        return entity;
    }

    public void updateEntity(UserEntity entity, User user) {
        entity.setEmail(user.getEmail());
        entity.setDisplayName(user.getDisplayName());
        entity.setStatus(user.getStatus().name());
        entity.setCreatedBy(user.getCreatedBy());
        entity.setUpdatedBy(user.getUpdatedBy());
    }
}
