package com.flabs.auth_service.auth.service;

import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.flabs.auth_service.auth.persistence.repository.AuthUserRepository;

@Service
public class PersistentUserDetailsService implements UserDetailsService {

    private static final Logger log = LoggerFactory.getLogger(PersistentUserDetailsService.class);

    private final AuthUserRepository userRepository;

    public PersistentUserDetailsService(AuthUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        String email = username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
        log.debug("Buscando usuario para autenticacion email='{}'", email);
        return userRepository.findByEmailIgnoreCase(email)
                .map(entity -> {
                    log.debug("Usuario encontrado email='{}' active={} role='{}'",
                            email, entity.isActive(), entity.getRoleCode());
                    return new PlatformUserDetails(entity);
                })
                .orElseThrow(() -> {
                    log.warn("Credenciales invalidas: usuario no encontrado email='{}'", email);
                    return new UsernameNotFoundException("User not found: " + email);
                });
    }
}
