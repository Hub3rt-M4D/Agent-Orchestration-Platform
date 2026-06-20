package com.flabs.api_gateway.security;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;

import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverter;
import org.springframework.security.web.server.SecurityWebFilterChain;

import reactor.core.publisher.Flux;

@Configuration
@EnableWebFluxSecurity
public class GatewaySecurityConfiguration {

    @Bean
    SecurityWebFilterChain springSecurityFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(exchanges -> exchanges
                        .pathMatchers(HttpMethod.POST,
                                "/auth-service/authenticate",
                                "/auth-service/refresh",
                                "/auth-service/logout").permitAll()
                        .pathMatchers("/actuator/**").permitAll()
                        .pathMatchers(HttpMethod.GET,
                                "/admin-service/departments",
                                "/admin-service/departments/**",
                                "/admin-service/roles",
                                "/admin-service/roles/**",
                                "/admin-service/authorities",
                                "/admin-service/authorities/**")
                        .hasAnyRole("ADMIN", "IT")
                        .pathMatchers("/admin-service", "/admin-service/**").hasRole("ADMIN")
                        .pathMatchers("/auth-service/users", "/auth-service/users/**").hasRole("ADMIN")
                        .pathMatchers("/authorization-service", "/authorization-service/**").hasRole("ADMIN")
                        .pathMatchers("/vault-service", "/vault-service/**").hasAnyRole("ADMIN", "IT")
                        .pathMatchers("/audit-service", "/audit-service/**").hasRole("ADMIN")
                        .pathMatchers("/compile-service/**").hasAnyRole("ADMIN", "IT")
                        .pathMatchers("/tools-execution-service/**").hasAnyRole("ADMIN", "IT")
                        .pathMatchers(HttpMethod.GET, "/workflow-service/llm-models/active").hasAnyRole("ADMIN", "IT", "USER")
                        .pathMatchers("/workflow-service/llm-models/**").hasRole("ADMIN")
                        .pathMatchers("/workflow-service/llm-models").hasRole("ADMIN")
                        .pathMatchers("/workflow-service/**").hasAnyRole("ADMIN", "IT", "USER")
                        .pathMatchers("/execution-service/admin/observability/**").hasAnyRole("ADMIN", "IT")
                        .pathMatchers("/execution-service/**").hasAnyRole("ADMIN", "IT", "USER")
                        .pathMatchers("/mcp-registry-service/user-connections/**").hasAnyRole("ADMIN", "IT", "USER")
                        .pathMatchers(HttpMethod.GET, "/mcp-registry-service/**").hasAnyRole("ADMIN", "IT")
                        .pathMatchers("/mcp-registry-service/**").hasRole("ADMIN")
                        // rag-service: open to any authenticated user. Per-department
                        // data isolation is enforced downstream from the JWT
                        // `department` claim the gateway injects, not by role here.
                        .pathMatchers("/rag-service/**").authenticated()
                        .anyExchange().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())))
                .build();
    }

    @Bean
    ReactiveJwtDecoder jwtDecoder(@Value("${app.security.jwt.secret}") String secret) {
        return NimbusReactiveJwtDecoder
                .withSecretKey(jwtSecretKey(secret))
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
    }

    @Bean
    ReactiveJwtAuthenticationConverter jwtAuthenticationConverter() {
        ReactiveJwtAuthenticationConverter converter = new ReactiveJwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwtGrantedAuthoritiesConverter());
        return converter;
    }

    private Converter<Jwt, Flux<GrantedAuthority>> jwtGrantedAuthoritiesConverter() {
        return jwt -> {
            LinkedHashSet<GrantedAuthority> grantedAuthorities = new LinkedHashSet<>();
            addAuthority(grantedAuthorities, jwt.getClaimAsString("role"));

            String scope = jwt.getClaimAsString("scope");
            if (scope != null) {
                for (String authority : scope.split("\\s+")) {
                    addAuthority(grantedAuthorities, authority);
                }
            }

            var authorities = jwt.getClaimAsStringList("authorities");
            if (authorities != null) {
                for (String authority : authorities) {
                    addAuthority(grantedAuthorities, authority);
                }
            }

            return Flux.fromIterable(grantedAuthorities);
        };
    }

    private void addAuthority(LinkedHashSet<GrantedAuthority> grantedAuthorities, String authority) {
        if (authority != null && !authority.isBlank()) {
            grantedAuthorities.add(new SimpleGrantedAuthority(authority.trim()));
        }
    }

    private SecretKeySpec jwtSecretKey(String secret) {
        byte[] secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (secretBytes.length < 32) {
            throw new IllegalStateException("app.security.jwt.secret must be at least 32 bytes");
        }
        return new SecretKeySpec(secretBytes, "HmacSHA256");
    }
}
