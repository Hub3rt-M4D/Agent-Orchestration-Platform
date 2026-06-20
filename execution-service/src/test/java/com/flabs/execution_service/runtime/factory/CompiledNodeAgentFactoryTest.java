package com.flabs.execution_service.runtime.factory;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flabs.execution_service.model.compiled.CompiledEdge;
import com.flabs.execution_service.model.compiled.CompiledNode;
import com.flabs.execution_service.model.compiled.CompiledNodeType;
import com.flabs.execution_service.model.compiled.CompiledWorkflow;
import com.flabs.execution_service.runtime.executor.UnsupportedNodeExecutors;
import com.google.adk.agents.BaseAgent;

import org.junit.jupiter.api.Test;

class CompiledNodeAgentFactoryTest {

    @Test
    void createWorkflowAgentWithNestedParallelChildrenDoesNotMutateCacheDuringCompute() {
        UUID workflowId = UUID.randomUUID();
        UUID entryId = UUID.randomUUID();
        UUID parallelId = UUID.randomUUID();
        UUID childId = UUID.randomUUID();

        CompiledNode entry = triggerNode(entryId, "entry");
        CompiledNode parallel = new CompiledNode(
                parallelId,
                CompiledNodeType.PARALLEL_EXECUTION_NODE,
                "parallel",
                "Parallel branches",
                true,
                30_000,
                null,
                Map.of(),
                Map.of(),
                Map.of("executionNodes", List.of(childId), "mergeStrategy", "shared_state"));
        CompiledNode child = triggerNode(childId, "nested_child");

        CompiledWorkflow workflow = new CompiledWorkflow(
                UUID.randomUUID(),
                workflowId,
                1,
                "test",
                "test",
                "hash",
                entryId,
                Map.of("triggerType", "MANUAL"),
                List.of(entryId, parallelId),
                List.of(entry, parallel, child),
                List.of(new CompiledEdge(entryId, parallelId, null, null)));

        UnsupportedNodeExecutors fallback = new UnsupportedNodeExecutors();
        CompiledNodeAgentFactory factory = new CompiledNodeAgentFactory(
                new ObjectMapper(),
                fallback,
                fallback,
                fallback,
                fallback,
                fallback,
                fallback);

        BaseAgent agent = assertDoesNotThrow(() -> factory.createWorkflowAgent(workflow));
        assertNotNull(agent);
    }

    private CompiledNode triggerNode(UUID id, String name) {
        return new CompiledNode(
                id,
                CompiledNodeType.TRIGGER_NODE,
                name,
                "Manual trigger",
                true,
                30_000,
                null,
                Map.of(),
                Map.of(),
                Map.of("triggerType", "MANUAL", "payloadKey", "trigger.payload"));
    }
}
