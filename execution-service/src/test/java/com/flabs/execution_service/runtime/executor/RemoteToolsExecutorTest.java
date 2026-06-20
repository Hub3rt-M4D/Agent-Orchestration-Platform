package com.flabs.execution_service.runtime.executor;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Collections;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.flabs.execution_service.proxy.ToolsExecutionServiceProxy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import feign.FeignException;
import feign.Request;
import feign.Response;

@ExtendWith(MockitoExtension.class)
class RemoteToolsExecutorTest {

    @Mock ToolsExecutionServiceProxy toolsProxy;

    RemoteToolsExecutor executor;

    private static final UUID NODE_ID = UUID.randomUUID();
    private static final String TOKEN = "glpat-abc123";
    private static final String GRAPH_TOKEN = "graph.header.payload";

    @BeforeEach
    void setUp() {
        executor = new RemoteToolsExecutor(toolsProxy, TOKEN, GRAPH_TOKEN);
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private ToolExecutor.ToolRequest gitLabRequest(String toolName, Map<String, Object> arguments) {
        return new ToolExecutor.ToolRequest(NODE_ID, "GITLAB", toolName, arguments, Duration.ofSeconds(30));
    }

    private ToolExecutor.ToolRequest graphRequest(String toolName, Map<String, Object> arguments) {
        return new ToolExecutor.ToolRequest(
                NODE_ID, "MICROSOFT_GRAPH", toolName, arguments, Duration.ofSeconds(30));
    }

    // ── auth resolution ───────────────────────────────────────────────────────

    @Test
    void execute_gitLabUsesConfiguredToken() throws Exception {
        when(toolsProxy.executeTool("create_issue", TOKEN, Map.of("project_id", 1L))).thenReturn("ok");

        executor.execute(gitLabRequest("create_issue", Map.of("project_id", 1L)));

        verify(toolsProxy).executeTool("create_issue", TOKEN, Map.of("project_id", 1L));
    }

    @Test
    void execute_microsoftGraphUsesConfiguredToken() throws Exception {
        when(toolsProxy.executeTool("list_emails", GRAPH_TOKEN, Map.of("top", 5))).thenReturn("ok");

        executor.execute(graphRequest("list_emails", Map.of("top", 5)));

        verify(toolsProxy).executeTool("list_emails", GRAPH_TOKEN, Map.of("top", 5));
    }

    @Test
    void execute_microsoftGraphAllowsMissingConfiguredToken() throws Exception {
        executor = new RemoteToolsExecutor(toolsProxy, TOKEN, "");
        when(toolsProxy.executeTool("list_emails", null, Map.of("top", 5))).thenReturn("ok");

        executor.execute(graphRequest("list_emails", Map.of("top", 5)));

        verify(toolsProxy).executeTool("list_emails", null, Map.of("top", 5));
    }

    @Test
    void execute_gitLabAllowsMissingConfiguredToken() throws Exception {
        executor = new RemoteToolsExecutor(toolsProxy, "", GRAPH_TOKEN);
        when(toolsProxy.executeTool("list_projects", null, Map.of("limit", 5))).thenReturn("ok");

        executor.execute(gitLabRequest("list_projects", Map.of("limit", 5)));

        verify(toolsProxy).executeTool("list_projects", null, Map.of("limit", 5));
    }

    // ── success path ──────────────────────────────────────────────────────────

    @Test
    void execute_successfulCall_returnsSuccessResult() throws Exception {
        Map<String, Object> output = Map.of("id", 99L, "title", "Fix bug");
        when(toolsProxy.executeTool("create_issue", TOKEN, Map.of())).thenReturn(output);

        ToolExecutor.ToolResult result = executor.execute(gitLabRequest("create_issue", Map.of()));

        assertThat(result.success()).isTrue();
        assertThat(result.output()).isEqualTo(output);
        assertThat(result.errorMessage()).isNull();
        assertThat(result.durationMillis()).isGreaterThanOrEqualTo(0);
    }

    @Test
    void execute_nullOutputFromProxy_stillReturnsSuccess() throws Exception {
        when(toolsProxy.executeTool("create_branch", TOKEN, Map.of())).thenReturn(null);

        ToolExecutor.ToolResult result = executor.execute(gitLabRequest("create_branch", Map.of()));

        assertThat(result.success()).isTrue();
        assertThat(result.output()).isNull();
    }

    // ── failure path ──────────────────────────────────────────────────────────

    @Test
    void execute_proxyThrowsException_returnsFailureResult() throws Exception {
        when(toolsProxy.executeTool("create_issue", TOKEN, Map.of()))
                .thenThrow(new RuntimeException("Connection refused"));

        ToolExecutor.ToolResult result = executor.execute(gitLabRequest("create_issue", Map.of()));

        assertThat(result.success()).isFalse();
        assertThat(result.errorMessage()).contains("Connection refused");
        assertThat(result.output()).isNull();
    }

    @Test
    void execute_feignErrorWithBody_returnsResponseBodyInFailureResult() throws Exception {
        when(toolsProxy.executeTool("get_me", GRAPH_TOKEN, Map.of()))
                .thenThrow(feignException(401, "{\"error\":\"InvalidAuthenticationToken\"}"));

        ToolExecutor.ToolResult result = executor.execute(graphRequest("get_me", Map.of()));

        assertThat(result.success()).isFalse();
        assertThat(result.errorMessage())
                .contains("[401]")
                .contains("InvalidAuthenticationToken");
    }

    @Test
    void execute_unknownApplication_returnsFailureResult() throws Exception {
        ToolExecutor.ToolRequest request = new ToolExecutor.ToolRequest(
                NODE_ID, "UNKNOWN_APP", "create_issue", Map.of(), Duration.ofSeconds(30));

        ToolExecutor.ToolResult result = executor.execute(request);

        assertThat(result.success()).isFalse();
        assertThat(result.errorMessage()).contains("Unsupported tool application");
    }

    // ── argument passthrough ──────────────────────────────────────────────────

    @Test
    void execute_passesArgumentsUnmodifiedToProxy() throws Exception {
        Map<String, Object> args = Map.of("project_id", 5L, "title", "My issue", "description", "Details");
        when(toolsProxy.executeTool("create_issue", TOKEN, args)).thenReturn(null);

        executor.execute(gitLabRequest("create_issue", args));

        verify(toolsProxy).executeTool("create_issue", TOKEN, args);
    }

    private FeignException feignException(int status, String body) {
        Request request = Request.create(
                Request.HttpMethod.POST,
                "/tools/get_me",
                Map.of(),
                null,
                StandardCharsets.UTF_8,
                null);
        Response response = Response.builder()
                .status(status)
                .reason("error")
                .request(request)
                .headers(Collections.emptyMap())
                .body(body, StandardCharsets.UTF_8)
                .build();
        return FeignException.errorStatus("ToolsExecutionServiceProxy#executeTool", response);
    }
}
