package com.flabs.execution_service.runtime.factory;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flabs.execution_service.model.compiled.CompiledNode;
import com.flabs.execution_service.model.compiled.CompiledNodeType;
import com.flabs.execution_service.runtime.agent.LlmWorkflowNodeAgent;
import com.google.adk.agents.BaseAgent;

import static org.assertj.core.api.Assertions.assertThat;

class LlmNodeAdkFactoryTest {

    @Test
    void create_addsSelectedMcpToolNamesToInstructions() throws Exception {
        UUID serverId = UUID.randomUUID();
        CompiledNode node = aiNode(Map.of(
                "model", "gemini-2.0-flash",
                "instructions", "Crea repositorios cuando el usuario lo pida.",
                "useTools", true,
                "toolNodes", List.of(Map.of(
                        "instructions", "Usa GitLab MCP para repositorios remotos.",
                        "serverIds", List.of(serverId.toString()),
                        "toolNamesByServer", Map.of(serverId.toString(), List.of(
                                "create_repository",
                                "search_repositories")))),
                "outputKey", "ai.output"));

        BaseAgent agent = new LlmNodeAdkFactory("gemini-2.0-flash")
                .create(node, context(node));

        assertThat(agent).isInstanceOf(LlmWorkflowNodeAgent.class);
        String instructions = instructions(agent);
        assertThat(instructions)
                .contains("Herramientas MCP disponibles")
                .contains("Usa GitLab MCP para repositorios remotos.")
                .contains("create_repository (server " + serverId + ")")
                .contains("search_repositories (server " + serverId + ")")
                .contains("No respondas solo con comandos shell locales");
    }

    private CompiledNode aiNode(Map<String, Object> spec) {
        return new CompiledNode(
                UUID.randomUUID(),
                CompiledNodeType.AI_NODE,
                "AI",
                "AI node",
                true,
                30_000,
                null,
                Map.of(),
                Map.of(),
                spec);
    }

    private NodeAgentFactoryContext context(CompiledNode node) {
        return new NodeAgentFactoryContext(new ObjectMapper(), Map.of(node.id(), node), ignored -> null);
    }

    private String instructions(BaseAgent agent) throws Exception {
        Field field = LlmWorkflowNodeAgent.class.getDeclaredField("instructions");
        field.setAccessible(true);
        return (String) field.get(agent);
    }
}
