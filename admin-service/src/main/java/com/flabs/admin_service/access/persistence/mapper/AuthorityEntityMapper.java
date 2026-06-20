package com.flabs.admin_service.access.persistence.mapper;

import org.springframework.stereotype.Component;

import com.flabs.admin_service.access.domain.Authority;
import com.flabs.admin_service.access.persistence.entity.AuthorityEntity;

@Component
public class AuthorityEntityMapper {

    public Authority toDomain(AuthorityEntity entity) {
        Authority authority = new Authority();
        authority.setId(entity.getId());
        authority.setCode(entity.getCode());
        authority.setName(entity.getName());
        authority.setDescription(entity.getDescription());
        authority.setCreatedAt(entity.getCreatedAt());
        authority.setUpdatedAt(entity.getUpdatedAt());
        return authority;
    }

    public AuthorityEntity toEntity(Authority authority) {
        AuthorityEntity entity = new AuthorityEntity();
        updateEntity(entity, authority);
        return entity;
    }

    public void updateEntity(AuthorityEntity entity, Authority authority) {
        entity.setCode(authority.getCode());
        entity.setName(authority.getName());
        entity.setDescription(authority.getDescription());
    }
}
