package com.flabs.execution_service.runtime.tool;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.flabs.execution_service.proxy.McpRegistryProxy;
import com.google.adk.tools.BaseTool;

@ExtendWith(MockitoExtension.class)
class RegistryMcpToolsetTest {

    @Mock McpRegistryProxy mcpRegistryProxy;

    @Test
    void getTools_enrichesBrokenGitlabSchemaAndForwardsArguments() {
        UUID serverId = UUID.randomUUID();
        when(mcpRegistryProxy.callTool(serverId, "search_repositories", Map.of("search", "Synapse")))
                .thenReturn(Map.of("text", "{\"count\":1}"));

        RegistryMcpToolset toolset = new RegistryMcpToolset(
                mcpRegistryProxy,
                serverId,
                "GitLab",
                List.of("search_repositories"));

        BaseTool tool = toolset.getTools(null).blockingFirst();

        Map<?, ?> schema = (Map<?, ?>) tool.declaration()
                .orElseThrow()
                .parametersJsonSchema()
                .orElseThrow();
        assertThat(schema.get("required")).isEqualTo(List.of("search"));
        assertThat(((Map<?, ?>) schema.get("properties")).containsKey("search")).isTrue();

        Map<String, Object> result = tool.runAsync(Map.of("search", "Synapse"), null).blockingGet();

        assertThat(result).containsEntry("text", "{\"count\":1}");
        verify(mcpRegistryProxy, never()).discoverTools(serverId);
        verify(mcpRegistryProxy).callTool(serverId, "search_repositories", Map.of("search", "Synapse"));
    }

    @Test
    void getTools_discoversWhenNoToolsAreSelected() {
        UUID serverId = UUID.randomUUID();
        when(mcpRegistryProxy.discoverTools(serverId)).thenReturn(List.of(
                new McpRegistryProxy.McpToolRecord(
                        "search_repositories",
                        "Search for GitLab projects",
                        new McpRegistryProxy.InputSchema(null, null, null))));

        RegistryMcpToolset toolset = new RegistryMcpToolset(
                mcpRegistryProxy,
                serverId,
                "GitLab",
                List.of());

        BaseTool tool = toolset.getTools(null).blockingFirst();

        assertThat(tool.name()).isEqualTo("search_repositories");
        verify(mcpRegistryProxy).discoverTools(serverId);
    }
}
