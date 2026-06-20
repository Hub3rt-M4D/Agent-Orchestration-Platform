package com.flabs.authorization_service.policy;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class AuthorizationPolicyService {

    private static final Logger log = LoggerFactory.getLogger(AuthorizationPolicyService.class);

    private final List<RoutePolicy> policies = List.of(
            new RoutePolicy(
                    "/admin-service",
                    Set.of("ROLE_ADMIN"),
                    Set.of("users:read"),
                    "Administracion de usuarios, roles, departamentos y permisos"),
            new RoutePolicy(
                    "/auth-service/users",
                    Set.of("ROLE_ADMIN"),
                    Set.of("users:create"),
                    "Alta y mantenimiento de usuarios que pueden iniciar sesion"),
            new RoutePolicy(
                    "/vault-service",
                    Set.of("ROLE_ADMIN", "ROLE_IT"),
                    Set.of("vault:read"),
                    "Lectura controlada de secretos de ejecucion"),
            new RoutePolicy(
                    "/workflow-service",
                    Set.of("ROLE_ADMIN", "ROLE_IT", "ROLE_USER"),
                    Set.of("workflow:read"),
                    "Gestion de flujos de trabajo"),
            new RoutePolicy(
                    "/execution-service/admin/observability",
                    Set.of("ROLE_ADMIN", "ROLE_IT"),
                    Set.of(),
                    "Observabilidad tecnica y funcional de ejecuciones"),
            new RoutePolicy(
                    "/execution-service",
                    Set.of("ROLE_ADMIN", "ROLE_IT", "ROLE_USER"),
                    Set.of("workflow:execute"),
                    "Ejecucion de nodos y workflows"),
            new RoutePolicy(
                    "/audit-service",
                    Set.of("ROLE_ADMIN"),
                    Set.of("logs:read"),
                    "Auditoria, monitoreo y logs"));

    public List<RoutePolicy> findPolicies() {
        return policies;
    }

    public AuthorizationDecision authorize(AuthorizationRequest request) {
        String path = request.path() == null ? "" : request.path();
        RoutePolicy policy = policies.stream()
                .filter(candidate -> path.startsWith(candidate.pathPrefix()))
                .findFirst()
                .orElse(null);

        if (policy == null) {
            log.warn("Sin politica para ruta path='{}' role={}", path, request.role());
            return new AuthorizationDecision(false, null, "No hay politica registrada para la ruta");
        }

        String role = request.role() == null ? "" : request.role().trim().toUpperCase(Locale.ROOT);
        if (!policy.allowedRoles().contains(role)) {
            log.warn("Acceso denegado por rol insuficiente path='{}' role={} requiredRoles={}",
                    path, role, policy.allowedRoles());
            return new AuthorizationDecision(false, policy.pathPrefix(), "El rol no tiene acceso a esta ruta");
        }

        Set<String> authorities = normalizeAuthorities(request.authorities());
        if (!policy.requiredAuthorities().isEmpty() && authorities.stream().noneMatch(policy.requiredAuthorities()::contains)) {
            log.warn("Acceso denegado por autoridad faltante path='{}' role={} required={} provided={}",
                    path, role, policy.requiredAuthorities(), authorities);
            return new AuthorizationDecision(false, policy.pathPrefix(), "Falta al menos una autoridad requerida");
        }

        log.debug("Acceso permitido path='{}' role={} policy='{}'", path, role, policy.pathPrefix());
        return new AuthorizationDecision(true, policy.pathPrefix(), "Acceso permitido");
    }

    private Set<String> normalizeAuthorities(Set<String> authorities) {
        LinkedHashSet<String> normalized = new LinkedHashSet<>();
        if (authorities == null) {
            return normalized;
        }
        for (String authority : authorities) {
            if (authority != null && !authority.isBlank()) {
                normalized.add(authority.trim().toLowerCase(Locale.ROOT));
            }
        }
        return normalized;
    }
}
