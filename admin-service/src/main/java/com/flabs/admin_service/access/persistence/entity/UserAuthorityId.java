package com.flabs.admin_service.access.persistence.entity;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class UserAuthorityId implements Serializable {

    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "authority_id")
    private UUID authorityId;

    public UserAuthorityId() {
    }

    public UserAuthorityId(UUID userId, UUID authorityId) {
        this.userId = userId;
        this.authorityId = authorityId;
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getAuthorityId() {
        return authorityId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof UserAuthorityId that)) {
            return false;
        }
        return Objects.equals(userId, that.userId) && Objects.equals(authorityId, that.authorityId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId, authorityId);
    }
}
