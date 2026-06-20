package com.flabs.api_gateway.security;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

@Component
public class UserContextHeaderFilter implements GlobalFilter, Ordered {

    private static final String USER_ID_HEADER = "X-User-Id";
    private static final String USER_EMAIL_HEADER = "X-User-Email";
    private static final String USER_ROLE_HEADER = "X-User-Role";
    private static final String USER_DEPARTMENT_HEADER = "X-User-Department";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        return exchange.getPrincipal()
                .cast(Authentication.class)
                .map(Authentication::getPrincipal)
                .filter(Jwt.class::isInstance)
                .cast(Jwt.class)
                .flatMap(jwt -> chain.filter(exchange.mutate().request(requestWithContext(exchange, jwt)).build()))
                .switchIfEmpty(Mono.defer(() -> chain.filter(exchange.mutate().request(requestWithContext(exchange, null)).build())));
    }

    @Override
    public int getOrder() {
        return Ordered.LOWEST_PRECEDENCE;
    }

    private ServerHttpRequest requestWithContext(ServerWebExchange exchange, Jwt jwt) {
        ServerHttpRequest.Builder builder = exchange.getRequest().mutate();
        builder.headers(headers -> {
            headers.remove(USER_ID_HEADER);
            headers.remove(USER_EMAIL_HEADER);
            headers.remove(USER_ROLE_HEADER);
            headers.remove(USER_DEPARTMENT_HEADER);
            if (jwt == null) return;
            setHeader(headers::set, USER_ID_HEADER, jwt.getClaimAsString("user_id"));
            setHeader(headers::set, USER_EMAIL_HEADER, jwt.getSubject());
            setHeader(headers::set, USER_ROLE_HEADER, jwt.getClaimAsString("role"));
            setHeader(headers::set, USER_DEPARTMENT_HEADER, jwt.getClaimAsString("department"));
        });
        return builder.build();
    }

    private void setHeader(HeaderSetter setter, String name, String value) {
        if (value != null && !value.isBlank()) {
            setter.set(name, value);
        }
    }

    @FunctionalInterface
    private interface HeaderSetter {
        void set(String name, String value);
    }
}
