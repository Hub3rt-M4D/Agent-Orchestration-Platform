package com.flabs.api_gateway;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.flabs.api_gateway.security.RagIdentityHeadersGatewayFilter;

@Configuration
public class ApiGatewayConfiguration {

    @Bean
    public RouteLocator getwayRouter(RouteLocatorBuilder builder,
            RagIdentityHeadersGatewayFilter ragIdentityHeadersFilter) {
        return builder.routes()
                .route(p -> p.path("/admin-service/**")
                        .filters(f -> f.stripPrefix(1))
                        .uri("lb://admin-service"))
                .route(p -> p.path("/auth-service/**")
                        .filters(f -> f.stripPrefix(1))
                        .uri("lb://auth-service"))
                .route(p -> p.path("/authorization-service/**")
                        .filters(f -> f.stripPrefix(1))
                        .uri("lb://authorization-service"))
                .route(p -> p.path("/vault-service/**")
                        .filters(f -> f.stripPrefix(1))
                        .uri("lb://vault-service"))
                .route(p -> p.path("/audit-service/**")
                        .filters(f -> f.stripPrefix(1))
                        .uri("lb://audit-service"))
                .route(p -> p.path("/tools-execution-service/**")
                        .filters(f -> f.stripPrefix(1))
                        .uri("lb://tools-execution-service"))
                .route(p -> p.path("/workflow-service/**")
                        .filters(f -> f.stripPrefix(1))
                        .uri("lb://workflow-service"))
                .route(p -> p.path("/compile-service/**")
                        .filters(f -> f.stripPrefix(1))
                        .uri("lb://compile-service"))
                .route(p -> p.path("/execution-service/**")
                        .filters(f -> f.stripPrefix(1))
                        .uri("lb://execution-service"))
                .route(p -> p.path("/mcp-registry-service/**")
                        .filters(f -> f.stripPrefix(1))
                        .uri("lb://mcp-registry-service"))
                // rag-service (Python/FastAPI) trusts gateway-injected identity
                // headers. The filter strips client-supplied X-User-* headers and
                // injects them from the verified JWT before forwarding.
                .route(p -> p.path("/rag-service/**")
                        .filters(f -> f.stripPrefix(1).filter(ragIdentityHeadersFilter))
                        .uri("lb://rag-service"))
                .build();
    }
}
