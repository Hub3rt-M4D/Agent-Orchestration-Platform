package com.flabs.auth_service.auth.web;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import com.flabs.auth_service.auth.persistence.entity.AuthUserEntity;
import com.flabs.auth_service.auth.service.PlatformUserDetails;
import com.flabs.auth_service.auth.service.RefreshTokenService;
import com.flabs.auth_service.auth.service.RefreshTokenService.IssuedRefreshToken;

@RestController
public class JwtAuthenticationController {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationController.class);

    private final JwtEncoder jwtEncoder;
    private final RefreshTokenService refreshTokenService;
    private final String issuer;
    private final long expirationSeconds;

    public JwtAuthenticationController(
            JwtEncoder jwtEncoder,
            RefreshTokenService refreshTokenService,
            @Value("${app.security.jwt.issuer:auth-service}") String issuer,
            @Value("${app.security.jwt.expiration-seconds:1800}") long expirationSeconds) {
        this.jwtEncoder = jwtEncoder;
        this.refreshTokenService = refreshTokenService;
        this.issuer = issuer;
        this.expirationSeconds = expirationSeconds;
    }

    @PostMapping("/authenticate")
    public JwtResponse authenticate(Authentication authentication) {
        if (!(authentication.getPrincipal() instanceof PlatformUserDetails user)) {
            log.warn("Intento de autenticacion con principal invalido type={}",
                    authentication.getPrincipal() == null ? "null" : authentication.getPrincipal().getClass().getSimpleName());
            throw new BadCredentialsException("Use basic credentials to authenticate");
        }
        log.debug("Generando token JWT userId={} email='{}' role={} authorities={}",
                user.getId(), user.getUsername(), user.getRoleCode(), user.getAuthorityCodes().size());
        IssuedRefreshToken refreshToken = refreshTokenService.issueForUserId(user.getId());
        JwtResponse response = createResponse(
                user.getId(),
                user.getUsername(),
                user.getDisplayName(),
                user.getRoleCode(),
                user.getDepartmentCode(),
                user.getAuthorityCodes(),
                refreshToken);
        log.info("Token JWT emitido userId={} email='{}' role={} expiresInSeconds={}",
                user.getId(), user.getUsername(), user.getRoleCode(), expirationSeconds);
        return response;
    }

    @PostMapping("/refresh")
    public JwtResponse refresh(@RequestBody RefreshTokenRequest request) {
        IssuedRefreshToken refreshToken = refreshTokenService.rotate(request == null ? null : request.refreshToken());
        AuthUserEntity user = refreshToken.user();
        log.debug("Renovando token JWT userId={} email='{}' role={}",
                user.getId(), user.getEmail(), user.getRoleCode());
        return createResponse(
                user.getId(),
                user.getEmail(),
                user.getDisplayName(),
                user.getRoleCode(),
                user.getDepartmentCode(),
                List.copyOf(user.getAuthorityCodes()),
                refreshToken);
    }

    @PostMapping("/logout")
    public void logout(@RequestBody RefreshTokenRequest request) {
        refreshTokenService.revoke(request == null ? null : request.refreshToken());
    }

    private JwtResponse createResponse(
            java.util.UUID userId,
            String email,
            String displayName,
            String role,
            String department,
            List<String> authorities,
            IssuedRefreshToken refreshToken) {
        AccessToken accessToken = createToken(email, userId, displayName, role, department, authorities);
        return new JwtResponse(
                accessToken.token(),
                refreshToken.token(),
                accessToken.expiresAt(),
                accessToken.expiresInSeconds(),
                refreshToken.expiresAt(),
                refreshToken.expiresInSeconds(),
                userId,
                email,
                displayName,
                role,
                department,
                authorities);
    }

    private AccessToken createToken(
            String subject,
            java.util.UUID userId,
            String displayName,
            String role,
            String department,
            List<String> authorities) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(expirationSeconds);
        String scope = createScope(authorities);
        log.debug("Construyendo claims JWT subject='{}' issuer='{}' scopeCount={}",
                subject, issuer, scope.isEmpty() ? 0 : scope.split(" ").length);
        var claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .expiresAt(expiresAt)
                .subject(subject)
                .claim("user_id", userId.toString())
                .claim("display_name", displayName)
                .claim("role", role)
                .claim("department", department)
                .claim("authorities", authorities)
                .claim("scope", scope)
                .build();

        JwsHeader headers = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(headers, claims)).getTokenValue();
        return new AccessToken(token, expiresAt, expirationSeconds);
    }

    private String createScope(List<String> authorities) {
        return authorities.stream()
                .collect(Collectors.joining(" "));
    }

    private record AccessToken(String token, Instant expiresAt, long expiresInSeconds) {
    }
}
