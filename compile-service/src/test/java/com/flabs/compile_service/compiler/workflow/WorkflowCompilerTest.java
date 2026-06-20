package com.flabs.compile_service.compiler.workflow;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import com.flabs.compile_service.compiler.node.NodeCompiler;
import com.flabs.compile_service.config.CompilerProperties;
import com.flabs.compile_service.model.LlmModelResponse;
import com.flabs.compile_service.model.NodeResponse;
import com.flabs.compile_service.model.NodeType;
import com.flabs.compile_service.model.WorkflowResponse;
import com.flabs.compile_service.model.compiled.CompiledNode;
import com.flabs.compile_service.model.compiled.CompiledNodeType;
import com.flabs.compile_service.model.compiled.CompiledWorkflow;
import com.flabs.compile_service.proxy.WorkflowServiceProxy;

class WorkflowCompilerTest {

    @Test
    void compilerPreparesTopLevelExecutionOrderAndParallelChildren() {
        UUID workflowId = UUID.randomUUID();
        UUID triggerId = UUID.randomUUID();
        UUID parallelId = UUID.randomUUID();
        UUID firstChildId = UUID.randomUUID();
        UUID disabledChildId = UUID.randomUUID();
        UUID tailId = UUID.randomUUID();

        WorkflowResponse workflow = workflow(workflowId, List.of(
                triggerId,
                firstChildId,
                disabledChildId,
                parallelId,
                tailId));
        workflow.setAdjacencyMatrix(Map.of(
                triggerId.toString(), List.of(parallelId.toString()),
                parallelId.toString(), List.of(tailId.toString())));

        NodeResponse trigger = node(triggerId, NodeType.TRIGGER_NODE, true);
        trigger.setExtra("triggerType", "MANUAL");

        NodeResponse parallel = node(parallelId, NodeType.PARALLEL_EXECUTION_NODE, true);
        parallel.setExtra("executionNodes", List.of(firstChildId.toString(), disabledChildId.toString()));

        NodeResponse firstChild = node(firstChildId, NodeType.CODE_NODE, true);
        firstChild.setExtra("language", "PYTHON");
        firstChild.setExtra("content", "print('ok')");
        firstChild.setExtra("outputKey", "child.output");

        NodeResponse disabledChild = node(disabledChildId, NodeType.CODE_NODE, false);
        disabledChild.setExtra("language", "PYTHON");
        disabledChild.setExtra("content", "print('skip')");
        disabledChild.setExtra("outputKey", "disabled.output");

        NodeResponse tail = node(tailId, NodeType.TRANSFORMATION_NODE, true);
        tail.setExtra("transformationType", "MAP_FIELDS");
        tail.setExtra("expression", "$.child");

        FakeWorkflowServiceProxy proxy = new FakeWorkflowServiceProxy(
                workflow,
                List.of(trigger, firstChild, disabledChild, parallel, tail));
        WorkflowCompiler compiler = new WorkflowCompiler(proxy, new NodeCompiler(proxy, compilerProperties()));

        CompiledWorkflow compiled = compiler.compile(workflowId);

        assertEquals(List.of(triggerId, parallelId, tailId), compiled.executionOrder());

        CompiledNode compiledParallel = compiled.nodes().stream()
                .filter(node -> node.type() == CompiledNodeType.PARALLEL_EXECUTION_NODE)
                .findFirst()
                .orElseThrow();
        assertEquals(List.of(firstChildId), compiledParallel.spec().get("executionNodes"));
    }

    private WorkflowResponse workflow(UUID workflowId, List<UUID> nodeIds) {
        WorkflowResponse workflow = new WorkflowResponse();
        workflow.setId(workflowId);
        workflow.setVersion(3);
        workflow.setTriggerType("MANUAL");
        workflow.setNodeIds(nodeIds);
        return workflow;
    }

    private NodeResponse node(UUID nodeId, NodeType type, boolean enabled) {
        NodeResponse node = new NodeResponse();
        node.setId(nodeId);
        node.setType(type);
        node.setName(type.name().toLowerCase());
        node.setDescription(type.name());
        node.setEnabled(enabled);
        node.setTimeout(30);
        return node;
    }

    private CompilerProperties compilerProperties() {
        CompilerProperties properties = new CompilerProperties();
        CompilerProperties.Ai ai = new CompilerProperties.Ai();
        ai.setDefaultModel("gemini-2.5-flash");
        properties.setAi(ai);
        return properties;
    }

    private static class FakeWorkflowServiceProxy implements WorkflowServiceProxy {

        private final WorkflowResponse workflow;
        private final Map<UUID, NodeResponse> nodesById = new LinkedHashMap<>();

        FakeWorkflowServiceProxy(WorkflowResponse workflow, List<NodeResponse> nodes) {
            this.workflow = workflow;
            nodes.forEach(node -> nodesById.put(node.getId(), node));
        }

        @Override
        public ResponseEntity<List<NodeResponse>> getNodesByWorkflowId(UUID workflowId) {
            return ResponseEntity.ok(List.copyOf(nodesById.values()));
        }

        @Override
        public ResponseEntity<WorkflowResponse> findByWorkflowId(UUID id) {
            return ResponseEntity.ok(workflow);
        }

        @Override
        public ResponseEntity<NodeResponse> findByNodeId(UUID id) {
            return ResponseEntity.ok(nodesById.get(id));
        }

        @Override
        public ResponseEntity<LlmModelResponse> findLlmModelById(UUID id) {
            return ResponseEntity.notFound().build();
        }
    }
}
