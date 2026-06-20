package com.flabs.api_gateway.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

/**
 * Identity-header filter for the {@code /rag-service} route.
 *
 * <p>rag-service (Python/FastAPI) does not verify JWTs itself; it trusts a
 * small set of {@code X-User-*} headers. This filter is the <em>only</em>
 * legitimate source of those headers, and it:
 *
 * <ol>
 *   <li>strips any client-supplied {@code X-User-*} / gateway-token headers so
 *       a caller cannot forge identity;</li>
 *   <li>injects {@code X-User-Department} from the verified JWT {@code department}
 *       claim — the active tenant-isolation axis;</li>
 *   <li>injects fixed neutral values for the axes not yet in use
 *       ({@code office=all}, {@code max-classification=restricted},
 *       {@code groups=""}) so rag-service's required-header contract is met
 *       without those axes adding any restriction. Wire them to real claims
 *       later by editing this filter only — rag-service stays untouched;</li>
 *   <li>injects the shared gateway-origin token (when configured) so
 *       rag-service can confirm the request actually transited the gateway.</li>
 * </ol>
 */
@Component
public class RagIdentityHeadersGatewayFilter implements GatewayFilter {

    private static final String H_OFFICE = "X-User-Office";
    private static final String H_DEPARTMENT = "X-User-Department";
    private static final String H_MAX_CLASSIFICATION = "X-User-Max-Classification";
    private static final String H_GROUPS = "X-User-Groups";
    private static final String H_GATEWAY_TOKEN = "X-Internal-Gateway-Token";

    private final String gatewayToken;

    public RagIdentityHeadersGatewayFilter(
            @Value("${app.gateway.shared-token:}") String gatewayToken) {
        this.gatewayToken = gatewayToken;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        return exchange.getPrincipal()
                .filter(JwtAuthenticationToken.class::isInstance)
                .cast(JwtAuthenticationToken.class)
                .map(token -> withIdentityHeaders(exchange, token.getToken()))
                // No JWT principal (should not happen on an authenticated
                // route, but fail safe): forward with all identity headers
                // stripped so nothing forged can reach rag-service.
                .defaultIfEmpty(stripIdentityHeaders(exchange))
                .flatMap(chain::filter);
    }

    private ServerWebExchange withIdentityHeaders(ServerWebExchange exchange, Jwt jwt) {
        String department = jwt.getClaimAsString("department");
        ServerHttpRequest request = exchange.getRequest().mutate()
                .headers(headers -> {
                    headers.remove(H_OFFICE);
                    headers.remove(H_DEPARTMENT);
                    headers.remove(H_MAX_CLASSIFICATION);
                    headers.remove(H_GROUPS);
                    headers.remove(H_GATEWAY_TOKEN);
                    // Active axis. A blank value is forwarded as blank on
                    // purpose: rag-service rejects it with 422, so a user with
                    // no department claim gets no corpus.
                    headers.set(H_DEPARTMENT, department == null ? "" : department);
                    // Neutralised axes (phase 1 = department-only isolation).
                    headers.set(H_OFFICE, "all");
                    headers.set(H_MAX_CLASSIFICATION, "restricted");
                    headers.set(H_GROUPS, "");
                    if (!gatewayToken.isBlank()) {
                        headers.set(H_GATEWAY_TOKEN, gatewayToken);
                    }
                })
                .build();
        return exchange.mutate().request(request).build();
    }

    private ServerWebExchange stripIdentityHeaders(ServerWebExchange exchange) {
        ServerHttpRequest request = exchange.getRequest().mutate()
                .headers(headers -> {
                    headers.remove(H_OFFICE);
                    headers.remove(H_DEPARTMENT);
                    headers.remove(H_MAX_CLASSIFICATION);
                    headers.remove(H_GROUPS);
                    headers.remove(H_GATEWAY_TOKEN);
                })
                .build();
        return exchange.mutate().request(request).build();
    }
}
