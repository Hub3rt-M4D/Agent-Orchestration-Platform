package com.flabs.mcp_registry_service.server;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class McpServerSeeder implements ApplicationRunner {

    private final McpServerRepository repository;
    private final SeedDefinition gitlabSeed;
    private final SeedDefinition microsoftGraphSeed;

    public McpServerSeeder(
            McpServerRepository repository,
            @Value("${app.mcp.seed.gitlab.enabled:true}") boolean gitlabEnabled,
            @Value("${app.mcp.seed.gitlab.url:http://gitlab-mcp:3001/mcp}") String gitlabUrl,
            @Value("${app.mcp.seed.gitlab.transport:STREAMABLE_HTTP}") String gitlabTransport,
            @Value("${app.mcp.seed.microsoft-graph.enabled:false}") boolean microsoftGraphEnabled,
            @Value("${app.mcp.seed.microsoft-graph.url:https://mcp.svc.cloud.microsoft/enterprise}") String microsoftGraphUrl,
            @Value("${app.mcp.seed.microsoft-graph.transport:STREAMABLE_HTTP}") String microsoftGraphTransport,
            @Value("${app.mcp.seed.microsoft-graph.auth-header-name:Authorization}") String microsoftGraphAuthHeaderName,
            @Value("${app.mcp.seed.microsoft-graph.auth-secret-key:}") String microsoftGraphAuthSecretKey) {
        this.repository = repository;
        this.gitlabSeed = new SeedDefinition(
                gitlabEnabled,
                "GitLab",
                "Servidor MCP interno para herramientas de GitLab.",
                gitlabUrl,
                gitlabTransport,
                null,
                null);
        this.microsoftGraphSeed = new SeedDefinition(
                microsoftGraphEnabled,
                "Microsoft Graph",
                "Servidor MCP para consultar Microsoft Graph API desde agentes.",
                microsoftGraphUrl,
                microsoftGraphTransport,
                microsoftGraphAuthHeaderName,
                microsoftGraphAuthSecretKey);
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seed(gitlabSeed);
        seed(microsoftGraphSeed);
    }

    private void seed(SeedDefinition seed) {
        if (!seed.enabled() || seed.url() == null || seed.url().isBlank()) {
            return;
        }

        TransportType transportType = TransportType.valueOf(seed.transport().trim().toUpperCase());

        McpServerEntity server = repository.findByNameIgnoreCase(seed.name())
                .orElseGet(McpServerEntity::new);
        server.setName(seed.name());
        server.setDescription(seed.description());
        server.setTransportType(transportType);
        server.setUrl(seed.url().trim());
        server.setCommand(null);
        server.setArgs(null);
        server.setAuthHeaderName(trimToNull(seed.authHeaderName()));
        server.setAuthSecretKey(trimToNull(seed.authSecretKey()));
        server.setStatus(McpServerStatus.ACTIVE);
        repository.save(server);
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private record SeedDefinition(
            boolean enabled,
            String name,
            String description,
            String url,
            String transport,
            String authHeaderName,
            String authSecretKey) {
    }
}
