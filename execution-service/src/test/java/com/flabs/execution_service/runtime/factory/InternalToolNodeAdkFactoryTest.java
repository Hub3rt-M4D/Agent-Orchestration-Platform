package com.flabs.execution_service.runtime.factory;

import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flabs.execution_service.model.compiled.CompiledNode;
import com.flabs.execution_service.model.compiled.CompiledNodeType;
import com.flabs.execution_service.runtime.agent.InternalToolNodeAgent;
import com.flabs.execution_service.runtime.executor.ToolExecutor;
import com.google.adk.agents.BaseAgent;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class InternalToolNodeAdkFactoryTest {

    @Mock
    ToolExecutor toolExecutor;

    private final ObjectMapper objectMapper = new ObjectMapper();

    // ── helpers ──────────────────────────────────────────────────────────────

    private CompiledNode internalToolNode(Map<String, Object> spec) {
        return new CompiledNode(
                UUID.randomUUID(),
                CompiledNodeType.INTERNAL_TOOL_NODE,
                "create issue node",
                "Creates a GitLab issue",
                true,
                10_000L,
                null,
                Map.of(),
                Map.of(),
                spec);
    }

    private NodeAgentFactoryContext context(CompiledNode node) {
        return new NodeAgentFactoryContext(objectMapper, Map.of(node.id(), node), n -> null);
    }

    private Map<String, Object> issueSpec() {
        return Map.of(
                "application", "GITLAB",
                "toolName", "create_issue",
                "inputMapping", Map.of("project_id", "state.projectId", "title", "state.title"),
                "outputMapping", Map.of(),
                "outputKey", "tool.output");
    }

    // ── nodeType ──────────────────────────────────────────────────────────────

    @Test
    void nodeType_returnsInternalToolNode() {
        InternalToolNodeAdkFactory factory = new InternalToolNodeAdkFactory(toolExecutor);
        assertThat(factory.nodeType()).isEqualTo(CompiledNodeType.INTERNAL_TOOL_NODE);
    }

    // ── create ────────────────────────────────────────────────────────────────

    @Test
    void create_returnsInternalToolNodeAgent() {
        InternalToolNodeAdkFactory factory = new InternalToolNodeAdkFactory(toolExecutor);
        CompiledNode node = internalToolNode(issueSpec());

        BaseAgent agent = factory.create(node, context(node));

        assertThat(agent).isInstanceOf(InternalToolNodeAgent.class);
    }

    @Test
    void create_agentNameIncludesNodeType() {
        InternalToolNodeAdkFactory factory = new InternalToolNodeAdkFactory(toolExecutor);
        CompiledNode node = internalToolNode(issueSpec());

        BaseAgent agent = factory.create(node, context(node));

        assertThat(agent.name()).contains("internal_tool_node");
    }

    @Test
    void create_agentDescriptionMatchesNode() {
        InternalToolNodeAdkFactory factory = new InternalToolNodeAdkFactory(toolExecutor);
        CompiledNode node = internalToolNode(issueSpec());

        BaseAgent agent = factory.create(node, context(node));

        assertThat(agent.description()).isEqualTo("Creates a GitLab issue");
    }

    @Test
    void create_withDifferentToolNames_returnsDistinctAgents() {
        InternalToolNodeAdkFactory factory = new InternalToolNodeAdkFactory(toolExecutor);

        CompiledNode issueNode = internalToolNode(Map.of(
                "application", "GITLAB", "toolName", "create_issue",
                "inputMapping", Map.of(), "outputMapping", Map.of(), "outputKey", "out"));
        CompiledNode branchNode = internalToolNode(Map.of(
                "application", "GITLAB", "toolName", "create_branch",
                "inputMapping", Map.of(), "outputMapping", Map.of(), "outputKey", "out"));

        BaseAgent agent1 = factory.create(issueNode, context(issueNode));
        BaseAgent agent2 = factory.create(branchNode, context(branchNode));

        assertThat(agent1.name()).isNotEqualTo(agent2.name());
    }
}
