package com.flabs.mcp_registry_service.server;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Sort;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import com.flabs.mcp_registry_service.proxy.ToolsExecutionProxy;
import com.flabs.mcp_registry_service.proxy.VaultProxy;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserMcpConnectionService")
class UserMcpConnectionServiceTest {

    private static final UUID SERVER_ID = UUID.fromString("bbbbbbbb-0000-0000-0000-000000000001");
    private static final UUID USER_ID = UUID.fromString("cccccccc-0000-0000-0000-000000000001");

    @Mock McpServerRepository serverRepository;
    @Mock McpToolPolicyRepository policyRepository;
    @Mock VaultProxy vaultProxy;
    @Mock ToolsExecutionProxy toolsExecutionProxy;
    @InjectMocks UserMcpConnectionService service;

    @Test
    @DisplayName("TC-UMC-001: executes Microsoft Graph tools with the user's personal token")
    void executesMicrosoftGraphWithUserToken() {
        McpServerEntity server = graphServer();
        Map<String, Object> arguments = Map.of("top", 5);
        Map<String, Object> expected = Map.of("status", "ok");
        when(serverRepository.findById(SERVER_ID)).thenReturn(Optional.of(server));
        when(vaultProxy.reveal(connectionKey())).thenReturn(new VaultProxy.SecretValue(connectionKey(), "user-graph-token"));
        when(toolsExecutionProxy.executeTool("list_emails", "user-graph-token", arguments)).thenReturn(expected);

        Object response = service.callTool(USER_ID, "ROLE_IT", "OPERACIONES", SERVER_ID, "list_emails", arguments);

        assertThat(response).isEqualTo(expected);
        verify(toolsExecutionProxy).executeTool("list_emails", "user-graph-token", arguments);
    }

    @Test
    @DisplayName("TC-UMC-002: rejects unsupported personal Microsoft Graph tools")
    void rejectsUnsupportedMicrosoftGraphTool() {
        when(serverRepository.findById(SERVER_ID)).thenReturn(Optional.of(graphServer()));
        when(vaultProxy.reveal(connectionKey())).thenReturn(new VaultProxy.SecretValue(connectionKey(), "user-graph-token"));

        assertThatThrownBy(() -> service.callTool(USER_ID, "ROLE_IT", "OPERACIONES", SERVER_ID, "unknown_tool", Map.of()))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> {
                    ResponseStatusException responseError = (ResponseStatusException) error;
                    assertThat(responseError.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(responseError.getReason()).contains("Unsupported personal Microsoft Graph MCP tool");
                });
        verifyNoInteractions(toolsExecutionProxy);
    }

    @Test
    @DisplayName("TC-UMC-003: executes personal GitLab create_branch through tools service")
    void executesGitLabCreateBranchWithUserToken() {
        McpServerEntity server = gitLabServer();
        Map<String, Object> arguments = Map.of(
                "project_id", "10",
                "branch", "agent/fix-vulnerable-code",
                "ref", "main");
        Map<String, Object> expected = Map.of("name", "agent/fix-vulnerable-code");
        when(serverRepository.findById(SERVER_ID)).thenReturn(Optional.of(server));
        when(vaultProxy.reveal(connectionKey())).thenReturn(new VaultProxy.SecretValue(connectionKey(), "user-gitlab-token"));
        when(toolsExecutionProxy.createGitLabBranch(
                "user-gitlab-token",
                10L,
                new ToolsExecutionProxy.GitLabBranchRequest("agent/fix-vulnerable-code", "main")))
                .thenReturn(expected);

        Object response = service.callTool(USER_ID, "ROLE_IT", "OPERACIONES", SERVER_ID, "create_branch", arguments);

        assertThat(response).isEqualTo(expected);
        verify(toolsExecutionProxy).createGitLabBranch(
                "user-gitlab-token",
                10L,
                new ToolsExecutionProxy.GitLabBranchRequest("agent/fix-vulnerable-code", "main"));
    }

    @Test
    @DisplayName("TC-UMC-004: executes personal GitLab create_or_update_file through tools service")
    void executesGitLabCreateOrUpdateFileWithUserToken() {
        McpServerEntity server = gitLabServer();
        Map<String, Object> arguments = Map.of(
                "project_id", "10",
                "file_path", "Vulnerable-Code.py",
                "content", "print('fixed')",
                "commit_message", "fix: repair vulnerable code demo",
                "branch", "agent/fix-vulnerable-code");
        Map<String, Object> expected = Map.of("filePath", "Vulnerable-Code.py");
        when(serverRepository.findById(SERVER_ID)).thenReturn(Optional.of(server));
        when(vaultProxy.reveal(connectionKey())).thenReturn(new VaultProxy.SecretValue(connectionKey(), "user-gitlab-token"));
        when(toolsExecutionProxy.updateGitLabFile(
                "user-gitlab-token",
                10L,
                new ToolsExecutionProxy.GitLabFileRequest(
                        "Vulnerable-Code.py",
                        "print('fixed')",
                        "fix: repair vulnerable code demo",
                        "agent/fix-vulnerable-code")))
                .thenReturn(expected);

        Object response = service.callTool(USER_ID, "ROLE_IT", "OPERACIONES", SERVER_ID, "create_or_update_file", arguments);

        assertThat(response).isEqualTo(expected);
        verify(toolsExecutionProxy).updateGitLabFile(
                "user-gitlab-token",
                10L,
                new ToolsExecutionProxy.GitLabFileRequest(
                        "Vulnerable-Code.py",
                        "print('fixed')",
                        "fix: repair vulnerable code demo",
                        "agent/fix-vulnerable-code"));
    }

    @Test
    @DisplayName("TC-UMC-005: does not mark Microsoft Graph connected without personal or service secret")
    void graphWithoutAnyTokenIsDisconnected() {
        when(vaultProxy.findAll()).thenReturn(List.of());
        when(serverRepository.findAll(Sort.by("name").ascending())).thenReturn(List.of(graphServer()));

        List<UserMcpConnectionResponse> response = service.findAvailable(USER_ID, "ROLE_IT", "OPERACIONES");

        assertThat(response).hasSize(1);
        assertThat(response.get(0).connected()).isFalse();
        assertThat(response.get(0).personalConnection()).isFalse();
        assertThat(response.get(0).serviceConnection()).isFalse();
    }

    private McpServerEntity graphServer() {
        McpServerEntity server = new McpServerEntity();
        ReflectionTestUtils.setField(server, "id", SERVER_ID);
        server.setName("Microsoft Graph");
        server.setUrl("https://mcp.svc.cloud.microsoft/enterprise");
        server.setTransportType(TransportType.STREAMABLE_HTTP);
        server.setStatus(McpServerStatus.ACTIVE);
        return server;
    }

    private McpServerEntity gitLabServer() {
        McpServerEntity server = new McpServerEntity();
        ReflectionTestUtils.setField(server, "id", SERVER_ID);
        server.setName("GitLab");
        server.setUrl("http://gitlab-mcp:3001/sse");
        server.setTransportType(TransportType.SSE);
        server.setStatus(McpServerStatus.ACTIVE);
        return server;
    }

    private String connectionKey() {
        return "mcp:" + SERVER_ID + ":user:" + USER_ID;
    }
}
