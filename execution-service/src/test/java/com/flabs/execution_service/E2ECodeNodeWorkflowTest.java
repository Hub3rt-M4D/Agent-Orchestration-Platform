package com.flabs.execution_service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flabs.execution_service.model.compiled.CompiledEdge;
import com.flabs.execution_service.model.compiled.CompiledNode;
import com.flabs.execution_service.model.compiled.CompiledNodeType;
import com.flabs.execution_service.model.compiled.CompiledWorkflow;
import com.flabs.execution_service.runner.AgentRunner;
import com.flabs.execution_service.runtime.executor.SandboxExecutor;
import com.flabs.execution_service.runtime.executor.SpelDecisionEvaluator;
import com.flabs.execution_service.runtime.executor.SpelTransformationExecutor;
import com.flabs.execution_service.runtime.executor.UnsupportedNodeExecutors;
import com.flabs.execution_service.runtime.factory.CompiledNodeAgentFactory;
import com.google.adk.agents.BaseAgent;

import org.junit.jupiter.api.Test;

/**
 * End-to-end validation of the CODE_NODE execution path.
 *
 * Uses a CapturingSandboxExecutor stub — no sandbox container needed.
 *
 * Workflows tested:
 *   TRIGGER → CODE_NODE
 */
class E2ECodeNodeWorkflowTest {

    // ── stub executor ─────────────────────────────────────────────────────────

    /**
     * Captures the last ExecutionRequest and returns a configurable result.
     * Allows tests to verify what the node sent to the executor.
     */
    static class CapturingSandboxExecutor implements SandboxExecutor {
        final AtomicReference<ExecutionRequest> captured = new AtomicReference<>();
        private final ExecutionResult result;

        CapturingSandboxExecutor(ExecutionResult result) {
            this.result = result;
        }

        @Override
        public ExecutionResult execute(ExecutionRequest request) {
            captured.set(request);
            return result;
        }
    }

    // ── factories ─────────────────────────────────────────────────────────────

    private CompiledNodeAgentFactory factoryWith(SandboxExecutor sandboxExecutor) {
        UnsupportedNodeExecutors fallback = new UnsupportedNodeExecutors();
        return new CompiledNodeAgentFactory(
                new ObjectMapper(),
                sandboxExecutor,
                fallback,
                new SpelTransformationExecutor(),
                new SpelDecisionEvaluator(),
                fallback,
                fallback);
    }

    // ── workflow builder ──────────────────────────────────────────────────────

    /** Builds a minimal TRIGGER → CODE_NODE workflow. */
    private CompiledWorkflow codeNodeWorkflow(
            UUID triggerId, UUID codeNodeId, Map<String, Object> codeSpec) {
        CompiledNode trigger = new CompiledNode(
                triggerId, CompiledNodeType.TRIGGER_NODE,
                "trigger", "Manual trigger",
                true, 30_000, null, Map.of(), Map.of(),
                Map.of("triggerType", "MANUAL", "payloadKey", "trigger.payload"));

        CompiledNode codeNode = new CompiledNode(
                codeNodeId, CompiledNodeType.CODE_NODE,
                "code_node", "Execute code",
                true, 30_000, null, Map.of(), Map.of(), codeSpec);

        return new CompiledWorkflow(
                UUID.randomUUID(), UUID.randomUUID(), 1,
                "test", "test", "test",
                triggerId,
                Map.of("triggerType", "MANUAL"),
                List.of(triggerId, codeNodeId),
                List.of(trigger, codeNode),
                List.of(new CompiledEdge(triggerId, codeNodeId, null, null)));
    }

    private Map<String, Object> runAndCollectState(
            BaseAgent agent, Map<String, Object> initialState) {
        Map<String, Object> state = new LinkedHashMap<>(initialState);
        AgentRunner.runStreaming(agent, "run", "test-user",
                        "session-" + UUID.randomUUID(), initialState)
                .blockingForEach(event -> {
                    Map<String, Object> delta = event.actions().stateDelta();
                    if (delta != null) state.putAll(delta);
                });
        return state;
    }

    // ── tests: inputs forwarding ──────────────────────────────────────────────

    @Test
    void codeNode_readsInputKeysFromSessionState() {
        CapturingSandboxExecutor stub = new CapturingSandboxExecutor(
                new SandboxExecutor.ExecutionResult(true, "done", null, 10, Map.of()));

        UUID triggerId = UUID.randomUUID();
        UUID codeNodeId = UUID.randomUUID();

        CompiledWorkflow workflow = codeNodeWorkflow(triggerId, codeNodeId, Map.of(
                "language", "python",
                "content", "print(inputs['score'])",
                "inputKeys", List.of("score"),
                "outputKey", "result"));

        BaseAgent agent = factoryWith(stub).createWorkflowAgent(workflow);
        runAndCollectState(agent, Map.of("score", 99));

        SandboxExecutor.ExecutionRequest captured = stub.captured.get();
        assertThat(captured).isNotNull();
        assertThat(captured.inputs()).containsEntry("score", 99);
    }

    @Test
    void codeNode_multipleInputKeys_allPassedToExecutor() {
        CapturingSandboxExecutor stub = new CapturingSandboxExecutor(
                new SandboxExecutor.ExecutionResult(true, "ok", null, 5, Map.of()));

        UUID triggerId = UUID.randomUUID();
        UUID codeNodeId = UUID.randomUUID();

        CompiledWorkflow workflow = codeNodeWorkflow(triggerId, codeNodeId, Map.of(
                "language", "python",
                "content", "pass",
                "inputKeys", List.of("a", "b", "c"),
                "outputKey", "out"));

        BaseAgent agent = factoryWith(stub).createWorkflowAgent(workflow);
        runAndCollectState(agent, Map.of("a", 1, "b", "hello", "c", true));

        SandboxExecutor.ExecutionRequest captured = stub.captured.get();
        assertThat(captured.inputs())
                .containsEntry("a", 1)
                .containsEntry("b", "hello")
                .containsEntry("c", true);
    }

    @Test
    void codeNode_noInputKeys_executorReceivesStandardContextInputs() {
        CapturingSandboxExecutor stub = new CapturingSandboxExecutor(
                new SandboxExecutor.ExecutionResult(true, "42", null, 3, Map.of()));

        UUID triggerId = UUID.randomUUID();
        UUID codeNodeId = UUID.randomUUID();

        CompiledWorkflow workflow = codeNodeWorkflow(triggerId, codeNodeId, Map.of(
                "language", "python",
                "content", "print(42)",
                "outputKey", "result"));

        BaseAgent agent = factoryWith(stub).createWorkflowAgent(workflow);
        runAndCollectState(agent, Map.of());

        assertThat(stub.captured.get().inputs())
                .containsKeys("workflow", "trigger", "nodes", "trigger.payload");
    }

    // ── tests: execution request content ─────────────────────────────────────

    @Test
    void codeNode_passesLanguageAndCodeToExecutor() {
        CapturingSandboxExecutor stub = new CapturingSandboxExecutor(
                new SandboxExecutor.ExecutionResult(true, "ok", null, 5, Map.of()));

        UUID triggerId = UUID.randomUUID();
        UUID codeNodeId = UUID.randomUUID();

        CompiledWorkflow workflow = codeNodeWorkflow(triggerId, codeNodeId, Map.of(
                "language", "javascript",
                "content", "console.log('hi')",
                "outputKey", "out"));

        BaseAgent agent = factoryWith(stub).createWorkflowAgent(workflow);
        runAndCollectState(agent, Map.of());

        SandboxExecutor.ExecutionRequest req = stub.captured.get();
        assertThat(req.language()).isEqualTo("javascript");
        assertThat(req.content()).isEqualTo("console.log('hi')");
        assertThat(req.nodeId()).isEqualTo(codeNodeId);
    }

    @Test
    void codeNode_timeoutFromNodeConfigPassedToExecutor() {
        CapturingSandboxExecutor stub = new CapturingSandboxExecutor(
                new SandboxExecutor.ExecutionResult(true, "ok", null, 5, Map.of()));

        UUID triggerId = UUID.randomUUID();
        UUID codeNodeId = UUID.randomUUID();

        // timeoutMs = 15_000 on the node
        CompiledNode trigger = new CompiledNode(
                triggerId, CompiledNodeType.TRIGGER_NODE, "trigger", "trigger",
                true, 30_000, null, Map.of(), Map.of(),
                Map.of("triggerType", "MANUAL", "payloadKey", "p"));
        CompiledNode codeNode = new CompiledNode(
                codeNodeId, CompiledNodeType.CODE_NODE, "code", "code",
                true, 15_000, null, Map.of(), Map.of(),
                Map.of("language", "python", "content", "pass", "outputKey", "out"));

        CompiledWorkflow workflow = new CompiledWorkflow(
                UUID.randomUUID(), UUID.randomUUID(), 1, "t", "t", "t",
                triggerId, Map.of("triggerType", "MANUAL"),
                List.of(triggerId, codeNodeId),
                List.of(trigger, codeNode),
                List.of(new CompiledEdge(triggerId, codeNodeId, null, null)));

        BaseAgent agent = factoryWith(stub).createWorkflowAgent(workflow);
        runAndCollectState(agent, Map.of());

        assertThat(stub.captured.get().timeout()).isEqualTo(Duration.ofMillis(15_000));
    }

    // ── tests: output → session state ────────────────────────────────────────

    @Test
    void codeNode_successOutput_writtenToOutputKeyInState() {
        CapturingSandboxExecutor stub = new CapturingSandboxExecutor(
                new SandboxExecutor.ExecutionResult(true, "Hello World\n", null, 10, Map.of()));

        UUID triggerId = UUID.randomUUID();
        UUID codeNodeId = UUID.randomUUID();

        CompiledWorkflow workflow = codeNodeWorkflow(triggerId, codeNodeId, Map.of(
                "language", "python",
                "content", "print('Hello World')",
                "outputKey", "code.result"));

        BaseAgent agent = factoryWith(stub).createWorkflowAgent(workflow);
        Map<String, Object> state = runAndCollectState(agent, Map.of());

        assertThat(state).containsEntry("code.result", "Hello World\n");
        assertThat(state).containsKey("nodes");
        @SuppressWarnings("unchecked")
        Map<String, Object> nodes = (Map<String, Object>) state.get("nodes");
        @SuppressWarnings("unchecked")
        Map<String, Object> codeNodeState = (Map<String, Object>) nodes.get(codeNodeId.toString());
        @SuppressWarnings("unchecked")
        Map<String, Object> outputs = (Map<String, Object>) codeNodeState.get("outputs");
        assertThat(outputs).containsEntry("code.result", "Hello World\n");
    }

    @Test
    void codeNode_outputUsedByDownstreamTransformation() {
        // Workflow: TRIGGER → CODE_NODE(outputKey="raw") → TRANSFORMATION(uses raw)
        CapturingSandboxExecutor stub = new CapturingSandboxExecutor(
                new SandboxExecutor.ExecutionResult(true, "42", null, 10, Map.of()));

        UUID triggerId = UUID.randomUUID();
        UUID codeNodeId = UUID.randomUUID();
        UUID transId    = UUID.randomUUID();

        CompiledNode trigger = new CompiledNode(
                triggerId, CompiledNodeType.TRIGGER_NODE, "t", "t",
                true, 30_000, null, Map.of(), Map.of(),
                Map.of("triggerType", "MANUAL", "payloadKey", "p"));
        CompiledNode code = new CompiledNode(
                codeNodeId, CompiledNodeType.CODE_NODE, "code", "code",
                true, 30_000, null, Map.of(), Map.of(),
                Map.of("language", "python", "content", "print(42)", "outputKey", "raw"));
        CompiledNode trans = new CompiledNode(
                transId, CompiledNodeType.TRANSFORMATION_NODE, "wrap", "wrap",
                true, 30_000, null, Map.of(), Map.of(),
                Map.of("transformationType", "TEMPLATE",
                       "expression", "result=${raw}",
                       "inputKeys", List.of("raw"),
                       "outputKey", "final"));

        CompiledWorkflow workflow = new CompiledWorkflow(
                UUID.randomUUID(), UUID.randomUUID(), 1, "t", "t", "t",
                triggerId, Map.of("triggerType", "MANUAL"),
                List.of(triggerId, codeNodeId, transId),
                List.of(trigger, code, trans),
                List.of(new CompiledEdge(triggerId, codeNodeId, null, null),
                        new CompiledEdge(codeNodeId, transId, null, null)));

        BaseAgent agent = factoryWith(stub).createWorkflowAgent(workflow);
        Map<String, Object> state = runAndCollectState(agent, Map.of());

        assertThat(state).containsEntry("raw", "42");
        assertThat(state).containsEntry("final", "result=42");
    }

    // ── tests: failure handling ───────────────────────────────────────────────

    @Test
    void codeNode_executorFailure_doesNotWriteOutputKey() {
        CapturingSandboxExecutor stub = new CapturingSandboxExecutor(
                new SandboxExecutor.ExecutionResult(false, null, "SyntaxError", 5, Map.of()));

        UUID triggerId = UUID.randomUUID();
        UUID codeNodeId = UUID.randomUUID();

        CompiledWorkflow workflow = codeNodeWorkflow(triggerId, codeNodeId, Map.of(
                "language", "python",
                "content", "def broken(",
                "outputKey", "should_not_appear"));

        BaseAgent agent = factoryWith(stub).createWorkflowAgent(workflow);
        Map<String, Object> state = runAndCollectState(agent, Map.of());

        assertThat(state).doesNotContainKey("should_not_appear");
    }

    @Test
    void codeNode_executorFailure_executorStillCapturesRequest() {
        CapturingSandboxExecutor stub = new CapturingSandboxExecutor(
                new SandboxExecutor.ExecutionResult(false, "", "timeout", 0, Map.of()));

        UUID triggerId = UUID.randomUUID();
        UUID codeNodeId = UUID.randomUUID();

        CompiledWorkflow workflow = codeNodeWorkflow(triggerId, codeNodeId, Map.of(
                "language", "python",
                "content", "import time; time.sleep(999)",
                "outputKey", "out"));

        BaseAgent agent = factoryWith(stub).createWorkflowAgent(workflow);
        runAndCollectState(agent, Map.of());

        assertThat(stub.captured.get()).isNotNull();
        assertThat(stub.captured.get().content()).isEqualTo("import time; time.sleep(999)");
    }
}
