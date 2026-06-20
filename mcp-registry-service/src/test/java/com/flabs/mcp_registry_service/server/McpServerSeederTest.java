package com.flabs.mcp_registry_service.server;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("McpServerSeeder")
class McpServerSeederTest {

    @Mock McpServerRepository repository;

    private McpServerSeeder seeder(boolean enabled, String url, String transport) {
        return new McpServerSeeder(
                repository,
                enabled,
                url,
                transport,
                false,
                "https://mcp.svc.cloud.microsoft/enterprise",
                "STREAMABLE_HTTP",
                "Authorization",
                "microsoft-graph-mcp-token");
    }

    private McpServerSeeder seederWithMicrosoftGraph(
            boolean graphEnabled,
            String graphUrl,
            String graphTransport,
            String graphAuthHeaderName,
            String graphAuthSecretKey) {
        return new McpServerSeeder(
                repository,
                false,
                "http://gitlab-mcp:3001/mcp",
                "STREAMABLE_HTTP",
                graphEnabled,
                graphUrl,
                graphTransport,
                graphAuthHeaderName,
                graphAuthSecretKey);
    }

    @Test
    @DisplayName("TC-SEED-001: creates GitLab server on first startup")
    void createsOnFirstStartup() throws Exception {
        McpServerSeeder s = seeder(true, "http://gitlab-mcp:3001/mcp", "STREAMABLE_HTTP");
        when(repository.findByNameIgnoreCase("GitLab")).thenReturn(Optional.empty());
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        s.run(null);

        ArgumentCaptor<McpServerEntity> captor = ArgumentCaptor.forClass(McpServerEntity.class);
        verify(repository).save(captor.capture());
        McpServerEntity saved = captor.getValue();
        assertThat(saved.getName()).isEqualTo("GitLab");
        assertThat(saved.getTransportType()).isEqualTo(TransportType.STREAMABLE_HTTP);
        assertThat(saved.getUrl()).isEqualTo("http://gitlab-mcp:3001/mcp");
        assertThat(saved.getStatus()).isEqualTo(McpServerStatus.ACTIVE);
    }

    @Test
    @DisplayName("TC-SEED-002: upserts existing GitLab server without creating duplicate")
    void upsetsExistingServer() throws Exception {
        McpServerSeeder s = seeder(true, "http://gitlab-mcp:3001/mcp", "STREAMABLE_HTTP");
        McpServerEntity existing = new McpServerEntity();
        ReflectionTestUtils.setField(existing, "id", UUID.randomUUID());
        existing.setName("GitLab");
        existing.setTransportType(TransportType.SSE);
        existing.setStatus(McpServerStatus.INACTIVE);
        when(repository.findByNameIgnoreCase("GitLab")).thenReturn(Optional.of(existing));
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        s.run(null);

        verify(repository, times(1)).save(existing);
        assertThat(existing.getTransportType()).isEqualTo(TransportType.STREAMABLE_HTTP);
        assertThat(existing.getStatus()).isEqualTo(McpServerStatus.ACTIVE);
        assertThat(existing.getUrl()).isEqualTo("http://gitlab-mcp:3001/mcp");
    }

    @Test
    @DisplayName("TC-SEED-003: clears auth fields on upsert to prevent stale credentials")
    void clearsAuthOnUpsert() throws Exception {
        McpServerSeeder s = seeder(true, "http://gitlab-mcp:3001/mcp", "STREAMABLE_HTTP");
        McpServerEntity existing = new McpServerEntity();
        existing.setName("GitLab");
        existing.setAuthHeaderName("Authorization");
        existing.setAuthSecretKey("vault/key");
        existing.setTransportType(TransportType.SSE);
        existing.setStatus(McpServerStatus.ACTIVE);
        when(repository.findByNameIgnoreCase("GitLab")).thenReturn(Optional.of(existing));
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        s.run(null);

        assertThat(existing.getAuthHeaderName()).isNull();
        assertThat(existing.getAuthSecretKey()).isNull();
    }

    @Test
    @DisplayName("TC-SEED-004: creates Microsoft Graph server with vault-backed Authorization header")
    void createsMicrosoftGraphServer() throws Exception {
        McpServerSeeder s = seederWithMicrosoftGraph(
                true,
                "https://mcp.svc.cloud.microsoft/enterprise",
                "STREAMABLE_HTTP",
                "Authorization",
                "microsoft-graph-mcp-token");
        when(repository.findByNameIgnoreCase("Microsoft Graph")).thenReturn(Optional.empty());
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        s.run(null);

        ArgumentCaptor<McpServerEntity> captor = ArgumentCaptor.forClass(McpServerEntity.class);
        verify(repository).save(captor.capture());
        McpServerEntity saved = captor.getValue();
        assertThat(saved.getName()).isEqualTo("Microsoft Graph");
        assertThat(saved.getDescription()).contains("Microsoft Graph API");
        assertThat(saved.getTransportType()).isEqualTo(TransportType.STREAMABLE_HTTP);
        assertThat(saved.getUrl()).isEqualTo("https://mcp.svc.cloud.microsoft/enterprise");
        assertThat(saved.getAuthHeaderName()).isEqualTo("Authorization");
        assertThat(saved.getAuthSecretKey()).isEqualTo("microsoft-graph-mcp-token");
        assertThat(saved.getStatus()).isEqualTo(McpServerStatus.ACTIVE);
    }

    @Test
    @DisplayName("TC-SEED-005: upserts existing Microsoft Graph server without duplicate")
    void upsertsExistingMicrosoftGraphServer() throws Exception {
        McpServerSeeder s = seederWithMicrosoftGraph(
                true,
                " https://mcp.svc.cloud.microsoft/enterprise ",
                "STREAMABLE_HTTP",
                " Authorization ",
                " graph/token ");
        McpServerEntity existing = new McpServerEntity();
        ReflectionTestUtils.setField(existing, "id", UUID.randomUUID());
        existing.setName("Microsoft Graph");
        existing.setTransportType(TransportType.SSE);
        existing.setStatus(McpServerStatus.INACTIVE);
        when(repository.findByNameIgnoreCase("Microsoft Graph")).thenReturn(Optional.of(existing));
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        s.run(null);

        verify(repository, times(1)).save(existing);
        assertThat(existing.getTransportType()).isEqualTo(TransportType.STREAMABLE_HTTP);
        assertThat(existing.getStatus()).isEqualTo(McpServerStatus.ACTIVE);
        assertThat(existing.getUrl()).isEqualTo("https://mcp.svc.cloud.microsoft/enterprise");
        assertThat(existing.getAuthHeaderName()).isEqualTo("Authorization");
        assertThat(existing.getAuthSecretKey()).isEqualTo("graph/token");
    }

    @Test
    @DisplayName("TC-SEED-006: skips seeding when enabled=false")
    void skipsWhenDisabled() throws Exception {
        McpServerSeeder s = seeder(false, "http://gitlab-mcp:3001/mcp", "STREAMABLE_HTTP");

        s.run(null);

        verifyNoInteractions(repository);
    }

    @Test
    @DisplayName("TC-SEED-007: skips seeding when URL is blank")
    void skipsWhenUrlBlank() throws Exception {
        McpServerSeeder s = seeder(true, "   ", "STREAMABLE_HTTP");

        s.run(null);

        verifyNoInteractions(repository);
    }

    @Test
    @DisplayName("TC-SEED-008: skips seeding when URL is null")
    void skipsWhenUrlNull() throws Exception {
        McpServerSeeder s = seeder(true, null, "STREAMABLE_HTTP");

        s.run(null);

        verifyNoInteractions(repository);
    }

    @Test
    @DisplayName("TC-SEED-009: seeds with SSE transport when configured")
    void seedsWithSseTransport() throws Exception {
        McpServerSeeder s = seeder(true, "http://gitlab-mcp:3001/sse", "SSE");
        when(repository.findByNameIgnoreCase("GitLab")).thenReturn(Optional.empty());
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        s.run(null);

        ArgumentCaptor<McpServerEntity> captor = ArgumentCaptor.forClass(McpServerEntity.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getTransportType()).isEqualTo(TransportType.SSE);
    }

    @Test
    @DisplayName("TC-SEED-010: trims whitespace from configured URL before saving")
    void trimsUrl() throws Exception {
        McpServerSeeder s = seeder(true, "  http://gitlab-mcp:3001/mcp  ", "STREAMABLE_HTTP");
        when(repository.findByNameIgnoreCase("GitLab")).thenReturn(Optional.empty());
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        s.run(null);

        ArgumentCaptor<McpServerEntity> captor = ArgumentCaptor.forClass(McpServerEntity.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getUrl()).isEqualTo("http://gitlab-mcp:3001/mcp");
    }
}
