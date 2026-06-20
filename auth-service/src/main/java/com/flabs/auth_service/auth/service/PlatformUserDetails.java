package com.flabs.auth_service.auth.service;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.flabs.auth_service.auth.persistence.entity.AuthUserEntity;

public class PlatformUserDetails implements UserDetails {

    private final UUID id;
    private final String email;
    private final String displayName;
    private final String passwordHash;
    private final String roleCode;
    private final String departmentCode;
    private final List<String> authorityCodes;
    private final boolean active;
    private final List<GrantedAuthority> authorities;

    public PlatformUserDetails(AuthUserEntity user) {
        this.id = user.getId();
        this.email = user.getEmail();
        this.displayName = user.getDisplayName();
        this.passwordHash = user.getPasswordHash();
        this.roleCode = user.getRoleCode();
        this.departmentCode = user.getDepartmentCode();
        this.authorityCodes = List.copyOf(user.getAuthorityCodes());
        this.active = user.isActive();
        LinkedHashSet<GrantedAuthority> grantedAuthorities = new LinkedHashSet<>();
        grantedAuthorities.add(new SimpleGrantedAuthority(roleCode));
        user.getAuthorityCodes().forEach(authority -> grantedAuthorities.add(new SimpleGrantedAuthority(authority)));
        this.authorities = List.copyOf(grantedAuthorities);
    }

    public UUID getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getRoleCode() {
        return roleCode;
    }

    public String getDepartmentCode() {
        return departmentCode;
    }

    public List<String> getAuthorityCodes() {
        return authorityCodes;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isEnabled() {
        return active;
    }
}
