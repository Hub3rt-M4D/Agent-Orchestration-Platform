package com.flabs.compile_service.compiler.workflow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import com.flabs.compile_service.compiler.node.NodeCompiler;
import com.flabs.compile_service.config.CompilerProperties;
import com.flabs.compile_service.model.NodeResponse;
import com.flabs.compile_service.model.NodeType;
import com.flabs.compile_service.model.WorkflowResponse;
import com.flabs.compile_service.model.compiled.CompiledNodeType;
import com.flabs.compile_service.model.compiled.CompiledWorkflow;
import com.flabs.compile_service.proxy.WorkflowServiceProxy;

@ExtendWith(MockitoExtension.class)
@DisplayName("WorkflowCompiler (Mockito)")
class WorkflowCompilerMockitoTest {

    @Mock
    private WorkflowServiceProxy proxy;

    private WorkflowCompiler compiler;

    @BeforeEach
    void setUp() {
        NodeCompiler nodeCompiler = new NodeCompiler(proxy, compilerProperties());
        compiler = new WorkflowCompiler(proxy, nodeCompiler);
    }

    // -------------------------------------------------------------------------
    // Test data helpers
    // -------------------------------------------------------------------------

    private WorkflowResponse workflow(UUID id, List<UUID> nodeIds) {
        WorkflowResponse w = new WorkflowResponse();
        w.setId(id);
        w.setVersion(1);
        w.setTriggerType("MANUAL");
        w.setNodeIds(nodeIds);
        return w;
    }

    private NodeResponse node(UUID id, NodeType type, boolean enabled) {
        NodeResponse n = new NodeResponse();
        n.setId(id);
        n.setType(type);
        n.setName(type.name().toLowerCase());
        n.setDescription(type.name());
        n.setEnabled(enabled);
        n.setTimeout(10);
        n.setMaxRetries(2);
        n.setRetryDelay(5);
        return n;
    }

    private CompilerProperties compilerProperties() {
        CompilerProperties properties = new CompilerProperties();
        CompilerProperties.Ai ai = new CompilerProperties.Ai();
        ai.setDefaultModel("gemini-2.5-flash");
        properties.setAi(ai);
        return properties;
    }

    private NodeResponse aiNode(UUID id) {
        NodeResponse n = node(id, NodeType.AI_NODE, true);
        n.setExtra("promptTemplate", "You are helpful.");
        n.setExtra("temperature", 70);
        n.setExtra("topP", 90);
        n.setExtra("maxTokens", 512);
        return n;
    }

    private NodeResponse toolNode(UUID id, UUID serverId) {
        NodeResponse n = node(id, NodeType.TOOL_NODE, true);
        n.setExtra("serverIds", List.of(serverId.toString()));
        n.setExtra("toolNamesByServer", Map.of(serverId.toString(), List.of("create_issue", "read_file")));
        n.setExtra("instructions", "Use these tools only when needed.");
        return n;
    }

    private NodeResponse ragNode(UUID id) {
        NodeResponse n = node(id, NodeType.RAG_NODE, true);
        n.setExtra("topK", 5);
        n.setExtra("similarityThreshold", 50);
        n.setExtra("chunkOverlap", 20);
        return n;
    }

    private void stubWorkflow(UUID wfId, WorkflowResponse wf) {
        when(proxy.findByWorkflowId(wfId)).thenReturn(ResponseEntity.ok(wf));
    }

    private void stubNodes(UUID wfId, List<NodeResponse> nodes) {
        // WorkflowCompiler calls compileForExecution(NodeResponse) directly — no
        // findByNodeId needed
        when(proxy.getNodesByWorkflowId(wfId)).thenReturn(ResponseEntity.ok(nodes));
    }

    // -------------------------------------------------------------------------
    // Proxy error paths
    // -------------------------------------------------------------------------

    @Nested
    @DisplayName("Proxy fetch failures")
    class FetchFailures {

        @Test
        @DisplayName("TC-WCM-001: null workflow body throws RuntimeException")
        void nullWorkflowBody() {
            UUID wfId = UUID.randomUUID();
            when(proxy.findByWorkflowId(wfId)).thenReturn(ResponseEntity.ok(null));

            RuntimeException ex = assertThrows(RuntimeException.class, () -> compiler.compile(wfId));
            assertTrue(ex.getMessage().contains("Workflow not found"));
        }

        @Test
        @DisplayName("TC-WCM-002: null nodes body throws RuntimeException")
        void nullNodesBody() {
            UUID wfId = UUID.randomUUID();
            stubWorkflow(wfId, workflow(wfId, List.of()));
            when(proxy.getNodesByWorkflowId(wfId)).thenReturn(ResponseEntity.ok(null));

            RuntimeException ex = assertThrows(RuntimeException.class, () -> compiler.compile(wfId));
            assertTrue(ex.getMessage().contains("No nodes found"));
        }

        @Test
        @DisplayName("TC-WCM-003: empty nodes list throws RuntimeException")
        void emptyNodesList() {
            UUID wfId = UUID.randomUUID();
            stubWorkflow(wfId, workflow(wfId, List.of()));
            when(proxy.getNodesByWorkflowId(wfId)).thenReturn(ResponseEntity.ok(List.of()));

            RuntimeException ex = assertThrows(RuntimeException.class, () -> compiler.compile(wfId));
            assertTrue(ex.getMessage().contains("No nodes found"));
        }
    }

    // -------------------------------------------------------------------------
    // Happy-path compilation
    // -------------------------------------------------------------------------

    @Nested
    @DisplayName("Compilation logic")
    class CompilationLogic {

        @Test
        @DisplayName("TC-WCM-004: single AI_NODE, no adjacency matrix")
        void singleNodeNoEdges() {
            UUID wfId = UUID.randomUUID();
            UUID nodeId = UUID.randomUUID();
            WorkflowResponse wf = workflow(wfId, List.of(nodeId));
            NodeResponse ai = aiNode(nodeId);

            stubWorkflow(wfId, wf);
            stubNodes(wfId, List.of(ai));

            CompiledWorkflow result = compiler.compile(wfId);

            assertEquals(wfId, result.workflowId());
            assertEquals(1, result.nodes().size());
            assertEquals(List.of(nodeId), result.executionOrder());
            assertEquals("compile-service.v1", result.compilerVersion());
            assertEquals("compiled-workflow.v1", result.contractVersion());
        }

        @Test
        @DisplayName("TC-WCM-005: TRIGGER_NODE is always chosen as entry node")
        void triggerNodeIsEntryNode() {
            UUID wfId = UUID.randomUUID();
            UUID triggerId = UUID.randomUUID();
            UUID aiId = UUID.randomUUID();

            WorkflowResponse wf = workflow(wfId, List.of(aiId, triggerId));
            NodeResponse trigger = node(triggerId, NodeType.TRIGGER_NODE, true);
            trigger.setExtra("triggerType", "MANUAL");
            NodeResponse ai = aiNode(aiId);

            stubWorkflow(wfId, wf);
            stubNodes(wfId, List.of(ai, trigger));

            CompiledWorkflow result = compiler.compile(wfId);

            assertEquals(triggerId, result.entryNodeId());
        }

        @Test
        @DisplayName("TC-WCM-006: no trigger node — first node with no incoming edges is entry")
        void noTriggerNodeEntryDetection() {
            UUID wfId = UUID.randomUUID();
            UUID aId = UUID.randomUUID();
            UUID bId = UUID.randomUUID();
            UUID cId = UUID.randomUUID();

            WorkflowResponse wf = workflow(wfId, List.of(aId, bId, cId));
            wf.setAdjacencyMatrix(Map.of(
                    aId.toString(), List.of(bId.toString()),
                    bId.toString(), List.of(cId.toString())));

            NodeResponse a = aiNode(aId);
            NodeResponse b = aiNode(bId);
            NodeResponse c = aiNode(cId);

            stubWorkflow(wfId, wf);
            stubNodes(wfId, List.of(a, b, c));

            CompiledWorkflow result = compiler.compile(wfId);

            assertEquals(aId, result.entryNodeId());
            assertEquals(List.of(aId, bId, cId), result.executionOrder());
        }

        @Test
        @DisplayName("TC-WCM-007: PARALLEL_EXECUTION_NODE — disabled child excluded from spec executionNodes")
        void parallelNodeDisabledChildExcluded() {
            UUID wfId = UUID.randomUUID();
            UUID triggerId = UUID.randomUUID();
            UUID parallelId = UUID.randomUUID();
            UUID enabledChildId = UUID.randomUUID();
            UUID disabledChildId = UUID.randomUUID();

            WorkflowResponse wf = workflow(wfId, List.of(triggerId, enabledChildId, disabledChildId, parallelId));
            wf.setAdjacencyMatrix(Map.of(triggerId.toString(), List.of(parallelId.toString())));

            NodeResponse trigger = node(triggerId, NodeType.TRIGGER_NODE, true);
            trigger.setExtra("triggerType", "MANUAL");

            NodeResponse parallel = node(parallelId, NodeType.PARALLEL_EXECUTION_NODE, true);
            parallel.setExtra("executionNodes", List.of(enabledChildId.toString(), disabledChildId.toString()));

            NodeResponse enabledChild = node(enabledChildId, NodeType.CODE_NODE, true);
            enabledChild.setExtra("language", "PYTHON");
            enabledChild.setExtra("content", "print('ok')");

            NodeResponse disabledChild = node(disabledChildId, NodeType.CODE_NODE, false);
            disabledChild.setExtra("language", "PYTHON");
            disabledChild.setExtra("content", "print('skip')");

            stubWorkflow(wfId, wf);
            stubNodes(wfId, List.of(trigger, enabledChild, disabledChild, parallel));

            CompiledWorkflow result = compiler.compile(wfId);

            // parallel node in executionOrder, its children not
            assertTrue(result.executionOrder().contains(parallelId));
            assertTrue(result.executionOrder().contains(triggerId));

            var compiledParallel = result.nodes().stream()
                    .filter(n -> n.type() == CompiledNodeType.PARALLEL_EXECUTION_NODE)
                    .findFirst().orElseThrow();

            @SuppressWarnings("unchecked")
            List<UUID> executionNodes = (List<UUID>) compiledParallel.spec().get("executionNodes");
            assertEquals(List.of(enabledChildId), executionNodes);
        }

        @Test
        @DisplayName("TC-WCM-008: null adjacency matrix → empty edges, source order used")
        void nullAdjacencyMatrixUsesSourceOrder() {
            UUID wfId = UUID.randomUUID();
            UUID aId = UUID.randomUUID();
            UUID bId = UUID.randomUUID();

            WorkflowResponse wf = workflow(wfId, List.of(aId, bId));
            // adjacencyMatrix left as null

            stubWorkflow(wfId, wf);
            stubNodes(wfId, List.of(aiNode(aId), aiNode(bId)));

            CompiledWorkflow result = compiler.compile(wfId);

            assertTrue(result.edges().isEmpty());
            assertEquals(List.of(aId, bId), result.executionOrder());
        }

        @Test
        @DisplayName("TC-WCM-009: adjacency matrix list format builds correct edges")
        void adjacencyMatrixListFormat() {
            UUID wfId = UUID.randomUUID();
            UUID aId = UUID.randomUUID();
            UUID bId = UUID.randomUUID();

            WorkflowResponse wf = workflow(wfId, List.of(aId, bId));
            wf.setAdjacencyMatrix(Map.of(aId.toString(), List.of(bId.toString())));

            stubWorkflow(wfId, wf);
            stubNodes(wfId, List.of(aiNode(aId), aiNode(bId)));

            CompiledWorkflow result = compiler.compile(wfId);

            assertEquals(1, result.edges().size());
            assertEquals(aId, result.edges().get(0).from());
            assertEquals(bId, result.edges().get(0).to());
        }

        @Test
        @DisplayName("TC-WCM-010: explicit edges format preserves condition and label")
        void explicitEdgesFormat() {
            UUID wfId = UUID.randomUUID();
            UUID aId = UUID.randomUUID();
            UUID bId = UUID.randomUUID();

            WorkflowResponse wf = workflow(wfId, List.of(aId, bId));
            wf.setAdjacencyMatrix(Map.of("edges", List.of(
                    Map.of("from", aId.toString(), "to", bId.toString(),
                            "condition", "$.result == 'ok'", "label", "on-success"))));

            stubWorkflow(wfId, wf);
            stubNodes(wfId, List.of(aiNode(aId), aiNode(bId)));

            CompiledWorkflow result = compiler.compile(wfId);

            assertEquals(1, result.edges().size());
            assertEquals("$.result == 'ok'", result.edges().get(0).condition());
            assertEquals("on-success", result.edges().get(0).label());
        }

        @Test
        @DisplayName("TC-WCM-011: TOOL_NODE attached to AI is encapsulated and removed from execution graph")
        void attachedToolNodeIsEncapsulatedInAiNode() {
            UUID wfId = UUID.randomUUID();
            UUID aiId = UUID.randomUUID();
            UUID toolId = UUID.randomUUID();
            UUID serverId = UUID.randomUUID();

            WorkflowResponse wf = workflow(wfId, List.of(aiId, toolId));
            wf.setAdjacencyMatrix(Map.of("edges", List.of(
                    Map.of("from", aiId.toString(), "to", toolId.toString(),
                            "label", "__ai_tool_attachment"))));

            stubWorkflow(wfId, wf);
            stubNodes(wfId, List.of(aiNode(aiId), toolNode(toolId, serverId)));

            CompiledWorkflow result = compiler.compile(wfId);

            assertEquals(List.of(aiId), result.executionOrder());
            assertTrue(result.edges().isEmpty());
            assertEquals(1, result.nodes().size());

            var compiledAi = result.nodes().getFirst();
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> toolNodes =
                    (List<Map<String, Object>>) compiledAi.spec().get("toolNodes");
            assertEquals(1, toolNodes.size());
            assertEquals(List.of(serverId), toolNodes.getFirst().get("serverIds"));
            assertEquals(Boolean.TRUE, compiledAi.spec().get("useTools"));
        }

        @Test
        @DisplayName("TC-WCM-011e: RAG_NODE attached to AI is exposed as a tool and removed from execution graph")
        void attachedRagNodeIsEncapsulatedInAiNode() {
            UUID wfId = UUID.randomUUID();
            UUID aiId = UUID.randomUUID();
            UUID ragId = UUID.randomUUID();

            WorkflowResponse wf = workflow(wfId, List.of(aiId, ragId));
            wf.setAdjacencyMatrix(Map.of("edges", List.of(
                    Map.of("from", aiId.toString(), "to", ragId.toString(),
                            "label", "__ai_tool_attachment"))));

            stubWorkflow(wfId, wf);
            stubNodes(wfId, List.of(aiNode(aiId), ragNode(ragId)));

            CompiledWorkflow result = compiler.compile(wfId);

            assertEquals(List.of(aiId), result.executionOrder());
            assertTrue(result.edges().isEmpty());
            assertEquals(1, result.nodes().size());

            var compiledAi = result.nodes().getFirst();
            assertEquals(Boolean.TRUE, compiledAi.spec().get("useTools"));
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> ragToolNodes =
                    (List<Map<String, Object>>) compiledAi.spec().get("ragToolNodes");
            assertEquals(1, ragToolNodes.size());
            assertEquals(ragId.toString(), ragToolNodes.getFirst().get("nodeId"));
            assertEquals(5, ragToolNodes.getFirst().get("topK"));
        }

        @Test
        @DisplayName("TC-WCM-011b: unattached TOOL_NODE fails contract validation")
        void unattachedToolNodeFailsContractValidation() {
            UUID wfId = UUID.randomUUID();
            UUID aiId = UUID.randomUUID();
            UUID toolId = UUID.randomUUID();
            UUID serverId = UUID.randomUUID();

            WorkflowResponse wf = workflow(wfId, List.of(aiId, toolId));

            stubWorkflow(wfId, wf);
            stubNodes(wfId, List.of(aiNode(aiId), toolNode(toolId, serverId)));

            IllegalStateException ex = assertThrows(IllegalStateException.class, () -> compiler.compile(wfId));
            assertTrue(ex.getMessage().contains("TOOL_NODE debe adjuntarse"));
        }

        @Test
        @DisplayName("TC-WCM-011c: TOOL_NODE cannot be connected as a regular execution edge")
        void toolNodeRegularExecutionEdgeFailsContractValidation() {
            UUID wfId = UUID.randomUUID();
            UUID aiId = UUID.randomUUID();
            UUID toolId = UUID.randomUUID();
            UUID serverId = UUID.randomUUID();

            WorkflowResponse wf = workflow(wfId, List.of(aiId, toolId));
            wf.setAdjacencyMatrix(Map.of("edges", List.of(
                    Map.of("from", aiId.toString(), "to", toolId.toString()))));

            stubWorkflow(wfId, wf);
            stubNodes(wfId, List.of(aiNode(aiId), toolNode(toolId, serverId)));

            IllegalStateException ex = assertThrows(IllegalStateException.class, () -> compiler.compile(wfId));
            assertTrue(ex.getMessage().contains("TOOL_NODE no es un paso ejecutable"));
        }

        @Test
        @DisplayName("TC-WCM-011d: tool attachment relation only allows AI_NODE to TOOL_NODE")
        void invalidToolAttachmentEdgeFailsContractValidation() {
            UUID wfId = UUID.randomUUID();
            UUID triggerId = UUID.randomUUID();
            UUID toolId = UUID.randomUUID();
            UUID serverId = UUID.randomUUID();

            WorkflowResponse wf = workflow(wfId, List.of(triggerId, toolId));
            wf.setAdjacencyMatrix(Map.of("edges", List.of(
                    Map.of("from", triggerId.toString(), "to", toolId.toString(),
                            "label", "__ai_tool_attachment"))));

            NodeResponse trigger = node(triggerId, NodeType.TRIGGER_NODE, true);
            trigger.setExtra("triggerType", "MANUAL");
            stubWorkflow(wfId, wf);
            stubNodes(wfId, List.of(trigger, toolNode(toolId, serverId)));

            IllegalStateException ex = assertThrows(IllegalStateException.class, () -> compiler.compile(wfId));
            assertTrue(ex.getMessage().contains("solo puede adjuntarse"));
        }

        @Test
        @DisplayName("TC-WCM-012: trigger type and cronExpression appear in trigger map")
        void triggerMapContainsTriggerTypeAndCron() {
            UUID wfId = UUID.randomUUID();
            UUID nodeId = UUID.randomUUID();

            WorkflowResponse wf = workflow(wfId, List.of(nodeId));
            wf.setTriggerType("CRON");
            wf.setCronExpression("0 9 * * MON");

            stubWorkflow(wfId, wf);
            stubNodes(wfId, List.of(aiNode(nodeId)));

            CompiledWorkflow result = compiler.compile(wfId);

            assertEquals("CRON", result.trigger().get("triggerType"));
            assertEquals("0 9 * * MON", result.trigger().get("cronExpression"));
        }

        @Test
        @DisplayName("TC-WCM-012: compiledWorkflowId is deterministic for same inputs")
        void compiledWorkflowIdIsDeterministic() {
            UUID wfId = UUID.randomUUID();
            UUID nodeId = UUID.randomUUID();

            WorkflowResponse wf = workflow(wfId, List.of(nodeId));
            NodeResponse ai = aiNode(nodeId);

            // stubs return the same data on every call — Mockito reuses them
            when(proxy.findByWorkflowId(wfId)).thenReturn(ResponseEntity.ok(wf));
            when(proxy.getNodesByWorkflowId(wfId)).thenReturn(ResponseEntity.ok(List.of(ai)));

            UUID first = compiler.compile(wfId).compiledWorkflowId();
            UUID second = compiler.compile(wfId).compiledWorkflowId();

            assertEquals(first, second);
        }
    }
}
