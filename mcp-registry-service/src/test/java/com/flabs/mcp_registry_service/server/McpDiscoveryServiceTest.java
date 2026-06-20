package com.flabs.mcp_registry_service.server;

import com.flabs.mcp_registry_service.proxy.VaultProxy;
import com.google.adk.tools.mcp.McpSessionManager;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpError;
import io.modelcontextprotocol.spec.McpSchema;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.MockedStatic;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("McpDiscoveryService")
class McpDiscoveryServiceTest {

    @Mock McpServerRepository repository;
    @Mock VaultProxy vaultProxy;
    @InjectMocks McpDiscoveryService discoveryService;

    static final UUID SERVER_ID = UUID.fromString("aaaaaaaa-0000-0000-0000-000000000001");

    private McpServerEntity activeEntity(String name, TransportType transport) {
        McpServerEntity e = new McpServerEntity();
        ReflectionTestUtils.setField(e, "id", SERVER_ID);
        e.setName(name);
        e.setTransportType(transport);
        e.setUrl("http://mcp.example.com/sse");
        e.setStatus(McpServerStatus.ACTIVE);
        return e;
    }

    private McpServerEntity inactiveEntity(String name) {
        McpServerEntity e = new McpServerEntity();
        ReflectionTestUtils.setField(e, "id", SERVER_ID);
        e.setName(name);
        e.setTransportType(TransportType.SSE);
        e.setStatus(McpServerStatus.INACTIVE);
        return e;
    }

    @SuppressWarnings("unchecked")
    private void injectSession(UUID id, McpSyncClient session) {
        ConcurrentHashMap<UUID, McpSyncClient> cache =
                (ConcurrentHashMap<UUID, McpSyncClient>) ReflectionTestUtils.getField(discoveryService, "sessionCache");
        assert cache != null;
        cache.put(id, session);
    }

    @SuppressWarnings("unchecked")
    private ConcurrentHashMap<UUID, McpSyncClient> sessionCache() {
        return (ConcurrentHashMap<UUID, McpSyncClient>) ReflectionTestUtils.getField(discoveryService, "sessionCache");
    }

    @Nested
    @DisplayName("discoverTools")
    class DiscoverTools {

        @Test
        @DisplayName("TC-MDS-001: throws 404 when server does not exist")
        void serverNotFound() {
            when(repository.findById(SERVER_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> discoveryService.discoverTools(SERVER_ID))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                            .isEqualTo(HttpStatus.NOT_FOUND));
        }

        @Test
        @DisplayName("TC-MDS-002: throws 400 when server is inactive")
        void serverInactive() {
            when(repository.findById(SERVER_ID)).thenReturn(Optional.of(inactiveEntity("GitHub")));

            assertThatThrownBy(() -> discoveryService.discoverTools(SERVER_ID))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                            .isEqualTo(HttpStatus.BAD_REQUEST));
        }

        @Test
        @DisplayName("TC-MDS-003: returns tools from cached SSE session")
        void sseReturnsTools() {
            McpSyncClient mockSession = mock(McpSyncClient.class);
            McpSchema.Tool tool = new McpSchema.Tool("search", null, "Search files", null, null, null, null);
            McpSchema.ListToolsResult result = new McpSchema.ListToolsResult(List.of(tool), null);
            when(mockSession.listTools()).thenReturn(result);

            when(repository.findById(SERVER_ID)).thenReturn(Optional.of(activeEntity("GitHub", TransportType.SSE)));
            injectSession(SERVER_ID, mockSession);

            List<McpToolResponse> tools = discoveryService.discoverTools(SERVER_ID);

            assertThat(tools).hasSize(1);
            assertThat(tools.get(0).name()).isEqualTo("search");
            assertThat(tools.get(0).description()).isEqualTo("Search files");
            assertThat(tools.get(0).inputSchema()).isNull();
        }

        @Test
        @DisplayName("TC-MDS-004: maps inputSchema fields when present")
        void mapsInputSchema() {
            McpSyncClient mockSession = mock(McpSyncClient.class);
            McpSchema.JsonSchema schema = new McpSchema.JsonSchema(
                    "object",
                    Map.of("query", Map.of("type", "string")),
                    List.of("query"),
                    null, null, null);
            McpSchema.Tool tool = new McpSchema.Tool("search", null, "desc", schema, null, null, null);
            McpSchema.ListToolsResult result = new McpSchema.ListToolsResult(List.of(tool), null);
            when(mockSession.listTools()).thenReturn(result);

            when(repository.findById(SERVER_ID)).thenReturn(Optional.of(activeEntity("GitHub", TransportType.SSE)));
            injectSession(SERVER_ID, mockSession);

            McpToolResponse.InputSchema inputSchema = discoveryService.discoverTools(SERVER_ID).get(0).inputSchema();

            assertThat(inputSchema).isNotNull();
            assertThat(inputSchema.type()).isEqualTo("object");
            assertThat(inputSchema.required()).containsExactly("query");
            assertThat(inputSchema.properties()).containsKey("query");
        }

        @Test
        @DisplayName("TC-MDS-005: throws 502 and evicts session on connection failure")
        void connectionFailureEvictsSession() {
            McpSyncClient mockSession = mock(McpSyncClient.class);
            when(mockSession.listTools()).thenThrow(new RuntimeException("Connection refused"));

            when(repository.findById(SERVER_ID)).thenReturn(Optional.of(activeEntity("GitHub", TransportType.SSE)));
            injectSession(SERVER_ID, mockSession);

            assertThatThrownBy(() -> discoveryService.discoverTools(SERVER_ID))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                            .isEqualTo(HttpStatus.BAD_GATEWAY));

            assertThat(sessionCache()).doesNotContainKey(SERVER_ID);
        }

        @Test
        @DisplayName("TC-MDS-016: returns local Microsoft Graph catalog without admin token")
        void microsoftGraphUsesLocalCatalog() {
            McpServerEntity server = activeEntity("Microsoft Graph", TransportType.STREAMABLE_HTTP);
            server.setUrl("https://mcp.svc.cloud.microsoft/enterprise");
            when(repository.findById(SERVER_ID)).thenReturn(Optional.of(server));

            List<McpToolResponse> tools = discoveryService.discoverTools(SERVER_ID);

            assertThat(tools).extracting(McpToolResponse::name)
                    .contains("get_me", "list_emails", "send_email");
            McpToolResponse sendEmail = tools.stream()
                    .filter(tool -> tool.name().equals("send_email"))
                    .findFirst()
                    .orElseThrow();
            assertThat(sendEmail.inputSchema().required()).contains("to", "subject", "body");
            verifyNoInteractions(vaultProxy);
        }

        @Test
        @DisplayName("TC-MDS-017: closes temporary StreamableHTTP session after discovery")
        void streamableHttpClosesSessionAfterDiscovery() {
            McpServerEntity server = activeEntity("GitLab", TransportType.STREAMABLE_HTTP);
            server.setUrl("http://gitlab-mcp:3001/mcp");
            McpSyncClient mockSession = mock(McpSyncClient.class);
            McpSchema.Tool tool = new McpSchema.Tool("list_projects", null, "List projects", null, null, null, null);
            when(mockSession.listTools()).thenReturn(new McpSchema.ListToolsResult(List.of(tool), null));
            when(repository.findById(SERVER_ID)).thenReturn(Optional.of(server));

            try (MockedStatic<McpSessionManager> sessions = mockStatic(McpSessionManager.class)) {
                sessions.when(() -> McpSessionManager.initializeSession(any())).thenReturn(mockSession);

                List<McpToolResponse> tools = discoveryService.discoverTools(SERVER_ID);

                assertThat(tools).hasSize(1);
                verify(mockSession).closeGracefully();
                verify(mockSession).close();
                assertThat(sessionCache()).doesNotContainKey(SERVER_ID);
            }
        }
    }

    @Nested
    @DisplayName("callTool")
    class CallTool {

        @Test
        @DisplayName("TC-MDS-006: throws 404 when server does not exist")
        void serverNotFound() {
            when(repository.findById(SERVER_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> discoveryService.callTool(SERVER_ID, "search", Map.of()))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                            .isEqualTo(HttpStatus.NOT_FOUND));
        }

        @Test
        @DisplayName("TC-MDS-007: throws 400 when server is inactive")
        void serverInactive() {
            when(repository.findById(SERVER_ID)).thenReturn(Optional.of(inactiveEntity("GitHub")));

            assertThatThrownBy(() -> discoveryService.callTool(SERVER_ID, "search", Map.of()))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                            .isEqualTo(HttpStatus.BAD_REQUEST));
        }

        @Test
        @DisplayName("TC-MDS-008: returns structured content when present")
        void returnsStructuredContent() {
            McpSyncClient mockSession = mock(McpSyncClient.class);
            Map<String, Object> structured = Map.of("files", List.of("Main.java"));
            McpSchema.CallToolResult result = McpSchema.CallToolResult.builder()
                    .content(List.of()).structuredContent(structured).isError(false).build();
            when(mockSession.callTool(any())).thenReturn(result);

            when(repository.findById(SERVER_ID)).thenReturn(Optional.of(activeEntity("GitHub", TransportType.SSE)));
            injectSession(SERVER_ID, mockSession);

            Object response = discoveryService.callTool(SERVER_ID, "list-files", Map.of("path", "/src"));

            assertThat(response).isEqualTo(structured);
        }

        @Test
        @DisplayName("TC-MDS-009: returns text map when single TextContent and no structured content")
        void returnsSingleTextContent() {
            McpSyncClient mockSession = mock(McpSyncClient.class);
            McpSchema.TextContent textContent = new McpSchema.TextContent("search result");
            McpSchema.CallToolResult result = McpSchema.CallToolResult.builder()
                    .content(List.of(textContent)).isError(false).build();
            when(mockSession.callTool(any())).thenReturn(result);

            when(repository.findById(SERVER_ID)).thenReturn(Optional.of(activeEntity("GitHub", TransportType.SSE)));
            injectSession(SERVER_ID, mockSession);

            Object response = discoveryService.callTool(SERVER_ID, "search", Map.of("query", "Main"));

            assertThat(response).isEqualTo(Map.of("text", "search result"));
        }

        @Test
        @DisplayName("TC-MDS-010: returns list when multiple TextContent items")
        void returnsMultipleTextContent() {
            McpSyncClient mockSession = mock(McpSyncClient.class);
            McpSchema.TextContent t1 = new McpSchema.TextContent("line one");
            McpSchema.TextContent t2 = new McpSchema.TextContent("line two");
            McpSchema.CallToolResult result = McpSchema.CallToolResult.builder()
                    .content(List.of(t1, t2)).isError(false).build();
            when(mockSession.callTool(any())).thenReturn(result);

            when(repository.findById(SERVER_ID)).thenReturn(Optional.of(activeEntity("GitHub", TransportType.SSE)));
            injectSession(SERVER_ID, mockSession);

            Object response = discoveryService.callTool(SERVER_ID, "search", Map.of());

            assertThat(response).isEqualTo(List.of("line one", "line two"));
        }

        @Test
        @DisplayName("TC-MDS-011: throws 502 when tool returns isError=true and includes error message")
        void toolReturnsError() {
            McpSyncClient mockSession = mock(McpSyncClient.class);
            McpSchema.TextContent errorContent = new McpSchema.TextContent("File not found");
            McpSchema.CallToolResult result = McpSchema.CallToolResult.builder()
                    .content(List.of(errorContent)).isError(true).build();
            when(mockSession.callTool(any())).thenReturn(result);

            when(repository.findById(SERVER_ID)).thenReturn(Optional.of(activeEntity("GitHub", TransportType.SSE)));
            injectSession(SERVER_ID, mockSession);

            assertThatThrownBy(() -> discoveryService.callTool(SERVER_ID, "search", Map.of()))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(ex -> {
                        ResponseStatusException rse = (ResponseStatusException) ex;
                        assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_GATEWAY);
                        assertThat(rse.getReason()).isEqualTo("File not found");
                    });
        }

        @Test
        @DisplayName("TC-MDS-012: throws 502 with RPC message when McpError has JSONRPCError")
        void mcpErrorWithJsonRpcMessage() {
            McpSyncClient mockSession = mock(McpSyncClient.class);
            McpSchema.JSONRPCResponse.JSONRPCError rpcError =
                    new McpSchema.JSONRPCResponse.JSONRPCError(-32001, "Permission denied", null);
            McpError mcpError = new McpError(rpcError);
            when(mockSession.callTool(any())).thenThrow(mcpError);

            when(repository.findById(SERVER_ID)).thenReturn(Optional.of(activeEntity("GitHub", TransportType.SSE)));
            injectSession(SERVER_ID, mockSession);

            assertThatThrownBy(() -> discoveryService.callTool(SERVER_ID, "restricted", Map.of()))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(ex -> {
                        ResponseStatusException rse = (ResponseStatusException) ex;
                        assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_GATEWAY);
                        assertThat(rse.getReason()).isEqualTo("Permission denied");
                    });
        }

        @Test
        @DisplayName("TC-MDS-013: throws 502 with fallback message when McpError has no JSONRPCError")
        void mcpErrorFallbackMessage() {
            McpSyncClient mockSession = mock(McpSyncClient.class);
            McpError mcpError = McpError.builder(-32603).message("upstream failure").build();
            when(mockSession.callTool(any())).thenThrow(mcpError);

            when(repository.findById(SERVER_ID)).thenReturn(Optional.of(activeEntity("GitHub", TransportType.SSE)));
            injectSession(SERVER_ID, mockSession);

            assertThatThrownBy(() -> discoveryService.callTool(SERVER_ID, "ping", Map.of()))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(ex -> {
                        ResponseStatusException rse = (ResponseStatusException) ex;
                        assertThat(rse.getStatusCode()).isEqualTo(HttpStatus.BAD_GATEWAY);
                        assertThat(rse.getReason()).isEqualTo("upstream failure");
                    });
        }

        @Test
        @DisplayName("TC-MDS-014: throws 502 and evicts session on generic connection exception")
        void connectionFailureEvictsSession() {
            McpSyncClient mockSession = mock(McpSyncClient.class);
            when(mockSession.callTool(any())).thenThrow(new RuntimeException("Broken pipe"));

            when(repository.findById(SERVER_ID)).thenReturn(Optional.of(activeEntity("GitHub", TransportType.SSE)));
            injectSession(SERVER_ID, mockSession);

            assertThatThrownBy(() -> discoveryService.callTool(SERVER_ID, "search", Map.of()))
                    .isInstanceOf(ResponseStatusException.class)
                    .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                            .isEqualTo(HttpStatus.BAD_GATEWAY));

            assertThat(sessionCache()).doesNotContainKey(SERVER_ID);
        }

        @Test
        @DisplayName("TC-MDS-015: does not call vault when session already cached")
        void cachedSessionSkipsVaultResolution() {
            McpServerEntity server = activeEntity("Secured", TransportType.SSE);
            server.setAuthHeaderName("Authorization");
            server.setAuthSecretKey("vault/token/my-key");

            McpSyncClient mockSession = mock(McpSyncClient.class);
            McpSchema.CallToolResult result = McpSchema.CallToolResult.builder()
                    .content(List.of(new McpSchema.TextContent("pong"))).isError(false).build();
            when(mockSession.callTool(any())).thenReturn(result);

            when(repository.findById(SERVER_ID)).thenReturn(Optional.of(server));
            injectSession(SERVER_ID, mockSession);

            discoveryService.callTool(SERVER_ID, "ping", Map.of());

            verifyNoInteractions(vaultProxy);
        }

        @Test
        @DisplayName("TC-MDS-018: closes temporary StreamableHTTP session after tool call")
        void streamableHttpClosesSessionAfterToolCall() {
            McpServerEntity server = activeEntity("GitLab", TransportType.STREAMABLE_HTTP);
            server.setUrl("http://gitlab-mcp:3001/mcp");
            McpSyncClient mockSession = mock(McpSyncClient.class);
            McpSchema.CallToolResult result = McpSchema.CallToolResult.builder()
                    .content(List.of(new McpSchema.TextContent("ok"))).isError(false).build();
            when(mockSession.callTool(any())).thenReturn(result);
            when(repository.findById(SERVER_ID)).thenReturn(Optional.of(server));

            try (MockedStatic<McpSessionManager> sessions = mockStatic(McpSessionManager.class)) {
                sessions.when(() -> McpSessionManager.initializeSession(any())).thenReturn(mockSession);

                Object response = discoveryService.callTool(SERVER_ID, "ping", Map.of());

                assertThat(response).isEqualTo(Map.of("text", "ok"));
                verify(mockSession).closeGracefully();
                verify(mockSession).close();
                assertThat(sessionCache()).doesNotContainKey(SERVER_ID);
            }
        }
    }
}
