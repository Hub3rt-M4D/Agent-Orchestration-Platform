package com.flabs.mcp_registry_service.server;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("McpServerService")
class McpServerServiceTest {

    @Mock McpServerRepository repository;
    @Mock McpToolPolicyRepository policyRepository;
    @InjectMocks McpServerService service;

    static final UUID ID = UUID.fromString("aaaaaaaa-0000-0000-0000-000000000001");

    private McpServerEntity entity(String name, TransportType transport, McpServerStatus status) {
        McpServerEntity e = new McpServerEntity();
        ReflectionTestUtils.setField(e, "id", ID);
        e.setName(name);
        e.setTransportType(transport);
        e.setStatus(status);
        return e;
    }

    private McpServerRequest sseRequest(String name) {
        return new McpServerRequest(name, "desc", TransportType.SSE,
                "http://mcp.example.com/sse", null, null, null, null, null);
    }

    private McpServerRequest stdioRequest(String name) {
        return new McpServerRequest(name, "desc", TransportType.STDIO,
                null, "npx", List.of("-y", "server"), null, null, null);
    }

    @Nested
    @DisplayName("findAll")
    class FindAll {

        @Test
        @DisplayName("TC-MSS-001: returns empty list when no servers registered")
        void empty() {
            when(repository.findAll(Sort.by("name").ascending())).thenReturn(List.of());
            assertThat(service.findAll()).isEmpty();
        }

        @Test
        @DisplayName("TC-MSS-002: maps entities to responses")
        void mapsEntities() {
            when(repository.findAll(Sort.by("name").ascending()))
                    .thenReturn(List.of(entity("GitHub", TransportType.SSE, McpServerStatus.ACTIVE)));

            assertThat(service.findAll()).hasSize(1)
                    .first().extracting(McpServerResponse::name).isEqualTo("GitHub");
        }
    }

    @Nested
    @DisplayName("findById")
    class FindById {

        @Test
        @DisplayName("TC-MSS-003: returns response for existing server")
        void found() {
            when(repository.findById(ID))
                    .thenReturn(Optional.of(entity("GitHub", TransportType.SSE, McpServerStatus.ACTIVE)));

            assertThat(service.findById(ID).name()).isEqualTo("GitHub");
        }

        @Test
        @DisplayName("TC-MSS-004: throws 404 when server does not exist")
        void notFound() {
            when(repository.findById(ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.findById(ID))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                            .isEqualTo(HttpStatus.NOT_FOUND));
        }
    }

    @Nested
    @DisplayName("create")
    class Create {

        @Test
        @DisplayName("TC-MSS-005: persists SSE server and sets ACTIVE status")
        void sseSuccess() {
            McpServerEntity saved = entity("GitHub", TransportType.SSE, McpServerStatus.ACTIVE);
            when(repository.findByNameIgnoreCase("GitHub")).thenReturn(Optional.empty());
            when(repository.save(any())).thenReturn(saved);

            McpServerResponse response = service.create(sseRequest("GitHub"));

            assertThat(response.name()).isEqualTo("GitHub");
            assertThat(response.status()).isEqualTo(McpServerStatus.ACTIVE);
            verify(repository).save(any());
        }

        @Test
        @DisplayName("TC-MSS-006: persists STDIO server successfully")
        void stdioSuccess() {
            McpServerEntity saved = entity("Local", TransportType.STDIO, McpServerStatus.ACTIVE);
            when(repository.findByNameIgnoreCase("Local")).thenReturn(Optional.empty());
            when(repository.save(any())).thenReturn(saved);

            assertThat(service.create(stdioRequest("Local")).name()).isEqualTo("Local");
        }

        @Test
        @DisplayName("TC-MSS-007: throws 409 when name already exists (case-insensitive)")
        void conflictName() {
            when(repository.findByNameIgnoreCase("GitHub"))
                    .thenReturn(Optional.of(entity("GitHub", TransportType.SSE, McpServerStatus.ACTIVE)));

            assertThatThrownBy(() -> service.create(sseRequest("GitHub")))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                            .isEqualTo(HttpStatus.CONFLICT));
        }

        @Test
        @DisplayName("TC-MSS-008: throws 400 when SSE transport has no URL")
        void sseRequiresUrl() {
            McpServerRequest req = new McpServerRequest("GitHub", null, TransportType.SSE,
                    null, null, null, null, null, null);

            assertThatThrownBy(() -> service.create(req))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                            .isEqualTo(HttpStatus.BAD_REQUEST));
        }

        @Test
        @DisplayName("TC-MSS-009: throws 400 when STDIO transport has no command")
        void stdioRequiresCommand() {
            McpServerRequest req = new McpServerRequest("Local", null, TransportType.STDIO,
                    null, null, null, null, null, null);

            assertThatThrownBy(() -> service.create(req))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                            .isEqualTo(HttpStatus.BAD_REQUEST));
        }

        @Test
        @DisplayName("TC-MSS-010: trims whitespace from name before conflict check and persistence")
        void trimName() {
            McpServerEntity saved = entity("GitHub", TransportType.SSE, McpServerStatus.ACTIVE);
            when(repository.findByNameIgnoreCase("GitHub")).thenReturn(Optional.empty());
            when(repository.save(any())).thenReturn(saved);

            service.create(new McpServerRequest("  GitHub  ", null, TransportType.SSE,
                    "http://example.com/sse", null, null, null, null, null));

            verify(repository).findByNameIgnoreCase("GitHub");
            ArgumentCaptor<McpServerEntity> captor = ArgumentCaptor.forClass(McpServerEntity.class);
            verify(repository).save(captor.capture());
            assertThat(captor.getValue().getName()).isEqualTo("GitHub");
        }
    }

    @Nested
    @DisplayName("update")
    class Update {

        @Test
        @DisplayName("TC-MSS-011: applies all fields from request to existing entity")
        void success() {
            McpServerEntity existing = entity("OldName", TransportType.SSE, McpServerStatus.ACTIVE);
            when(repository.findById(ID)).thenReturn(Optional.of(existing));
            when(repository.existsByNameIgnoreCaseAndIdNot("NewName", ID)).thenReturn(false);
            when(repository.save(existing)).thenReturn(existing);

            service.update(ID, sseRequest("NewName"));

            assertThat(existing.getName()).isEqualTo("NewName");
            assertThat(existing.getUrl()).isEqualTo("http://mcp.example.com/sse");
        }

        @Test
        @DisplayName("TC-MSS-012: throws 409 when new name conflicts with another server")
        void nameConflict() {
            when(repository.findById(ID))
                    .thenReturn(Optional.of(entity("Old", TransportType.SSE, McpServerStatus.ACTIVE)));
            when(repository.existsByNameIgnoreCaseAndIdNot("NewName", ID)).thenReturn(true);

            assertThatThrownBy(() -> service.update(ID, sseRequest("NewName")))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                            .isEqualTo(HttpStatus.CONFLICT));
        }

        @Test
        @DisplayName("TC-MSS-013: throws 404 when server does not exist")
        void notFound() {
            when(repository.findById(ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.update(ID, sseRequest("X")))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                            .isEqualTo(HttpStatus.NOT_FOUND));
        }

        @Test
        @DisplayName("TC-MSS-014: throws 400 when updating to SSE with no URL")
        void updateSseRequiresUrl() {
            McpServerRequest req = new McpServerRequest("Server", null, TransportType.SSE,
                    null, null, null, null, null, null);

            assertThatThrownBy(() -> service.update(ID, req))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                            .isEqualTo(HttpStatus.BAD_REQUEST));
        }
    }

    @Nested
    @DisplayName("updateStatus")
    class UpdateStatus {

        @Test
        @DisplayName("TC-MSS-015: changes status from ACTIVE to INACTIVE")
        void deactivate() {
            McpServerEntity e = entity("GitHub", TransportType.SSE, McpServerStatus.ACTIVE);
            when(repository.findById(ID)).thenReturn(Optional.of(e));
            when(repository.save(e)).thenReturn(e);

            McpServerResponse response = service.updateStatus(ID,
                    new McpServerStatusRequest(McpServerStatus.INACTIVE));

            assertThat(response.status()).isEqualTo(McpServerStatus.INACTIVE);
            assertThat(e.getStatus()).isEqualTo(McpServerStatus.INACTIVE);
        }

        @Test
        @DisplayName("TC-MSS-016: re-activates an INACTIVE server")
        void reactivate() {
            McpServerEntity e = entity("GitHub", TransportType.SSE, McpServerStatus.INACTIVE);
            when(repository.findById(ID)).thenReturn(Optional.of(e));
            when(repository.save(e)).thenReturn(e);

            McpServerResponse response = service.updateStatus(ID,
                    new McpServerStatusRequest(McpServerStatus.ACTIVE));

            assertThat(response.status()).isEqualTo(McpServerStatus.ACTIVE);
        }

        @Test
        @DisplayName("TC-MSS-017: throws 404 when server does not exist")
        void notFound() {
            when(repository.findById(ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.updateStatus(ID, new McpServerStatusRequest(McpServerStatus.ACTIVE)))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                            .isEqualTo(HttpStatus.NOT_FOUND));
        }
    }

    @Nested
    @DisplayName("delete")
    class Delete {

        @Test
        @DisplayName("TC-MSS-018: removes existing server from repository")
        void success() {
            McpServerEntity e = entity("GitHub", TransportType.SSE, McpServerStatus.ACTIVE);
            when(repository.findById(ID)).thenReturn(Optional.of(e));

            service.delete(ID);

            verify(policyRepository).deleteByServerId(ID);
            verify(repository).delete(e);
        }

        @Test
        @DisplayName("TC-MSS-019: throws 404 when server does not exist")
        void notFound() {
            when(repository.findById(ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.delete(ID))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                            .isEqualTo(HttpStatus.NOT_FOUND));
        }
    }
}
