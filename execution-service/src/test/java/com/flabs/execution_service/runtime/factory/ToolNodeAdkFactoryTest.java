package com.flabs.execution_service.runtime.factory;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flabs.execution_service.model.compiled.CompiledNode;
import com.flabs.execution_service.model.compiled.CompiledNodeType;
import com.flabs.execution_service.proxy.McpRegistryProxy;
import com.flabs.execution_service.proxy.VaultProxy;
import com.google.adk.agents.BaseAgent;
import com.google.adk.agents.LlmAgent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ToolNodeAdkFactoryTest {

    @Mock McpRegistryProxy mcpRegistryProxy;
    @Mock VaultProxy vaultProxy;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private static final String DEFAULT_MODEL = "gemini-2.0-flash";

    // ── helpers ──────────────────────────────────────────────────────────────

    private ToolNodeAdkFactory factory() {
        return new ToolNodeAdkFactory(toolsetFactory(), DEFAULT_MODEL);
    }

    private McpToolsetFactory toolsetFactory() {
        return new McpToolsetFactory(mcpRegistryProxy, vaultProxy, objectMapper);
    }

    private CompiledNode toolNode(Map<String, Object> spec) {
        return new CompiledNode(
                UUID.randomUUID(),
                CompiledNodeType.TOOL_NODE,
                "gitlab tool agent",
                "LLM with GitLab tools",
                true,
                15_000L,
                null,
                Map.of(),
                Map.of(),
                spec);
    }

    private NodeAgentFactoryContext context(CompiledNode node) {
        return new NodeAgentFactoryContext(objectMapper, Map.of(node.id(), node), n -> null);
    }

    private McpRegistryProxy.McpServerRecord sseServer(UUID serverId, String authHeader, String secretKey) {
        return new McpRegistryProxy.McpServerRecord(
                serverId, "gitlab-mcp", "GitLab MCP Server",
                McpRegistryProxy.TransportType.SSE, "http://mcp.gitlab.local/sse",
                null, List.of(), authHeader, secretKey,
                McpRegistryProxy.McpServerStatus.ACTIVE,
                UUID.randomUUID(), LocalDateTime.now(), LocalDateTime.now());
    }

    private McpRegistryProxy.McpServerRecord stdioServer(UUID serverId) {
        return new McpRegistryProxy.McpServerRecord(
                serverId, "local-mcp", "Local STDIO MCP",
                McpRegistryProxy.TransportType.STDIO, null,
                "/usr/bin/mcp-server", List.of("--port", "8080"),
                null, null, McpRegistryProxy.McpServerStatus.ACTIVE,
                UUID.randomUUID(), LocalDateTime.now(), LocalDateTime.now());
    }

    // ── nodeType ──────────────────────────────────────────────────────────────

    @Test
    void nodeType_returnsToolNode() {
        assertThat(factory().nodeType()).isEqualTo(CompiledNodeType.TOOL_NODE);
    }

    // ── model resolution ──────────────────────────────────────────────────────

    @Test
    void create_usesModelFromSpec_whenProvided() {
        UUID serverId = UUID.randomUUID();
        when(mcpRegistryProxy.findById(serverId)).thenReturn(sseServer(serverId, "X-Token", "key"));
        when(vaultProxy.reveal("key")).thenReturn(new VaultProxy.SecretValue("key", "tok"));

        CompiledNode node = toolNode(Map.of(
                "model", "gemini-1.5-pro",
                "instructions", "Use GitLab tools",
                "serverIds", List.of(serverId.toString()),
                "outputKey", "out"));

        BaseAgent agent = factory().create(node, context(node));

        assertThat(agent).isInstanceOf(LlmAgent.class);
        assertThat(((LlmAgent) agent).model().toString()).contains("gemini-1.5-pro");
    }

    @Test
    void create_fallsBackToDefaultModel_whenSpecModelIsBlank() {
        UUID serverId = UUID.randomUUID();
        when(mcpRegistryProxy.findById(serverId)).thenReturn(sseServer(serverId, "X-Token", "key"));
        when(vaultProxy.reveal("key")).thenReturn(new VaultProxy.SecretValue("key", "tok"));

        CompiledNode node = toolNode(Map.of(
                "instructions", "Use tools",
                "serverIds", List.of(serverId.toString()),
                "outputKey", "out"));

        BaseAgent agent = factory().create(node, context(node));

        assertThat(((LlmAgent) agent).model().toString()).contains(DEFAULT_MODEL);
    }

    @Test
    void create_noDefaultModel_noSpecModel_throwsException() {
        ToolNodeAdkFactory factoryNoDefault = new ToolNodeAdkFactory(toolsetFactory(), null);

        CompiledNode node = toolNode(Map.of(
                "instructions", "Use tools",
                "serverIds", List.of(),
                "outputKey", "out"));

        assertThatThrownBy(() -> factoryNoDefault.create(node, context(node)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("model is required");
    }

    // ── server resolution ─────────────────────────────────────────────────────

    @Test
    void create_lookUpEachServerIdFromRegistry() {
        UUID server1 = UUID.randomUUID();
        UUID server2 = UUID.randomUUID();
        when(mcpRegistryProxy.findById(server1)).thenReturn(sseServer(server1, "X-Token", "key1"));
        when(mcpRegistryProxy.findById(server2)).thenReturn(sseServer(server2, "X-Token", "key2"));
        when(vaultProxy.reveal("key1")).thenReturn(new VaultProxy.SecretValue("key1", "tok1"));
        when(vaultProxy.reveal("key2")).thenReturn(new VaultProxy.SecretValue("key2", "tok2"));

        CompiledNode node = toolNode(Map.of(
                "instructions", "Use tools",
                "serverIds", List.of(server1.toString(), server2.toString()),
                "outputKey", "out"));

        BaseAgent agent = factory().create(node, context(node));

        assertThat(agent).isInstanceOf(LlmAgent.class);
    }

    @Test
    void create_stdioServer_throwsConfigurationError() {
        UUID serverId = UUID.randomUUID();
        when(mcpRegistryProxy.findById(serverId)).thenReturn(stdioServer(serverId));

        CompiledNode node = toolNode(Map.of(
                "instructions", "Use tools",
                "serverIds", List.of(serverId.toString()),
                "outputKey", "out"));

        assertThatThrownBy(() -> factory().create(node, context(node)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("STDIO MCP servers");
    }

    @Test
    void create_emptyServerIds_createsAgentWithoutTools() {
        CompiledNode node = toolNode(Map.of(
                "instructions", "Analyze and respond",
                "serverIds", List.of(),
                "outputKey", "out"));

        BaseAgent agent = factory().create(node, context(node));

        assertThat(agent).isInstanceOf(LlmAgent.class);
    }

    @Test
    void create_registryThrowsForOneServer_throwsConfigurationError() {
        UUID badServer = UUID.randomUUID();
        when(mcpRegistryProxy.findById(badServer)).thenThrow(new RuntimeException("Not found"));

        CompiledNode node = toolNode(Map.of(
                "instructions", "Use tools",
                "serverIds", List.of(badServer.toString()),
                "outputKey", "out"));

        assertThatThrownBy(() -> factory().create(node, context(node)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No se pudo crear toolset MCP");
    }

    // ── agent properties ──────────────────────────────────────────────────────

    @Test
    void create_agentNameIncludesToolNodeType() {
        CompiledNode node = toolNode(Map.of(
                "instructions", "Use tools",
                "serverIds", List.of(),
                "outputKey", "out"));

        BaseAgent agent = factory().create(node, context(node));

        assertThat(agent.name()).contains("tool_node");
    }
}
