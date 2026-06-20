package com.flabs.execution_service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flabs.execution_service.model.compiled.CompiledEdge;
import com.flabs.execution_service.model.compiled.CompiledNode;
import com.flabs.execution_service.model.compiled.CompiledNodeType;
import com.flabs.execution_service.model.compiled.CompiledWorkflow;
import com.flabs.execution_service.runner.AgentRunner;
import com.flabs.execution_service.runtime.executor.SpelDecisionEvaluator;
import com.flabs.execution_service.runtime.executor.UnsupportedNodeExecutors;
import com.flabs.execution_service.runtime.executor.SpelTransformationExecutor;
import com.flabs.execution_service.runtime.factory.CompiledNodeAgentFactory;
import com.google.adk.agents.BaseAgent;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

/**
 * End-to-end validation of the workflow execution pipeline without requiring
 * external services (no config-server, no workflow-service, no Gemini API).
 *
 * Workflow under test:
 *
 *   TRIGGER → TRANSFORMATION(double) → DECISION(>10? 'high':'low')
 *                                           ├─[high]─ TRANSFORMATION(template HIGH)
 *                                           └─[low]──  TRANSFORMATION(template LOW)
 *
 * This exercises:
 *   - GraphWorkflowAgent conditional routing via edges
 *   - SpelDecisionEvaluator (expression evaluation + selectedRoute)
 *   - SpelTransformationExecutor (SPEL arithmetic + TEMPLATE interpolation)
 *   - TriggerNodeAgent (entry node, state initialization)
 *   - State sharing across nodes via session state
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class E2EWorkflowValidationTest {

    // Node IDs — stable across both test scenarios
    private final UUID workflowId = UUID.randomUUID();
    private final UUID triggerId  = UUID.randomUUID();
    private final UUID trans1Id   = UUID.randomUUID();
    private final UUID decId      = UUID.randomUUID();
    private final UUID trans2Id   = UUID.randomUUID(); // high path
    private final UUID trans3Id   = UUID.randomUUID(); // low path

    private CompiledNodeAgentFactory factory;
    private CompiledWorkflow workflow;

    @BeforeAll
    void setup() {
        UnsupportedNodeExecutors fallback = new UnsupportedNodeExecutors();
        factory = new CompiledNodeAgentFactory(
                new ObjectMapper(),
                fallback,
                fallback,
                new SpelTransformationExecutor(),
                new SpelDecisionEvaluator(),
                fallback,
                fallback);

        // ── Node: TRIGGER ──────────────────────────────────────────────────────
        CompiledNode triggerNode = new CompiledNode(
                triggerId, CompiledNodeType.TRIGGER_NODE,
                "trigger", "Manual trigger",
                true, 30_000, null, Map.of(), Map.of(),
                Map.of("triggerType", "MANUAL", "payloadKey", "trigger.payload"));

        // ── Node: TRANSFORMATION 1 (SPEL — doubles raw_value) ─────────────────
        CompiledNode trans1Node = new CompiledNode(
                trans1Id, CompiledNodeType.TRANSFORMATION_NODE,
                "double_value", "Multiply raw_value by 2",
                true, 30_000, null, Map.of(), Map.of(),
                Map.of(
                        "transformationType", "SPEL",
                        "expression", "#inputs['raw_value'] * 2",
                        "inputKeys", List.of("raw_value"),
                        "outputKey", "processed_value"));

        // ── Node: DECISION ─────────────────────────────────────────────────────
        // Stores result as: category.route = "high" | "low"
        CompiledNode decNode = new CompiledNode(
                decId, CompiledNodeType.DECISION_NODE,
                "route_decision", "Route based on processed_value",
                true, 30_000, null, Map.of(), Map.of(),
                Map.of(
                        "expression", "#state['processed_value'] > 10 ? 'high' : 'low'",
                        "resultKey", "category"));

        // ── Node: TRANSFORMATION 2 (TEMPLATE — high path) ─────────────────────
        CompiledNode trans2Node = new CompiledNode(
                trans2Id, CompiledNodeType.TRANSFORMATION_NODE,
                "high_message", "Build HIGH result message",
                true, 30_000, null, Map.of(), Map.of(),
                Map.of(
                        "transformationType", "TEMPLATE",
                        "expression", "Result is HIGH: ${processed_value}",
                        "inputKeys", List.of("processed_value"),
                        "outputKey", "final_result"));

        // ── Node: TRANSFORMATION 3 (TEMPLATE — low path) ──────────────────────
        CompiledNode trans3Node = new CompiledNode(
                trans3Id, CompiledNodeType.TRANSFORMATION_NODE,
                "low_message", "Build LOW result message",
                true, 30_000, null, Map.of(), Map.of(),
                Map.of(
                        "transformationType", "TEMPLATE",
                        "expression", "Result is LOW: ${processed_value}",
                        "inputKeys", List.of("processed_value"),
                        "outputKey", "final_result"));

        // ── Edges ──────────────────────────────────────────────────────────────
        List<CompiledEdge> edges = List.of(
                new CompiledEdge(triggerId, trans1Id, null, null),      // unconditional
                new CompiledEdge(trans1Id, decId,    null, null),       // unconditional
                new CompiledEdge(decId,    trans2Id, "high", "high"),   // condition = route label
                new CompiledEdge(decId,    trans3Id, "low",  "low"));   // condition = route label

        workflow = new CompiledWorkflow(
                UUID.randomUUID(), workflowId, 1,
                "test-compiler", "test-contract", "test-hash",
                triggerId,
                Map.of("triggerType", "MANUAL"),
                List.of(triggerId, trans1Id, decId, trans2Id, trans3Id),
                List.of(triggerNode, trans1Node, decNode, trans2Node, trans3Node),
                edges);
    }

    // ── Helper ─────────────────────────────────────────────────────────────────

    private Map<String, Object> runAndCollectState(Map<String, Object> initialState) {
        BaseAgent agent = factory.createWorkflowAgent(workflow);
        Map<String, Object> state = new LinkedHashMap<>(initialState);

        AgentRunner.runStreaming(agent, "validate", "test-user",
                        "session-" + UUID.randomUUID(), initialState)
                .blockingForEach(event -> {
                    Map<String, Object> delta = event.actions().stateDelta();
                    if (delta != null && !delta.isEmpty()) {
                        state.putAll(delta);
                    }
                });

        return state;
    }

    // ── Tests ──────────────────────────────────────────────────────────────────

    @Test
    void triggerNodeInitializesPayloadKey() {
        Map<String, Object> state = runAndCollectState(Map.of("raw_value", 7));
        assertTrue(state.containsKey("trigger.payload"),
                "TRIGGER node should initialize trigger.payload in state");
    }

    @Test
    void transformationNodeDoublesInputViaSpel() {
        Map<String, Object> state = runAndCollectState(Map.of("raw_value", 7));
        Object processed = state.get("processed_value");
        assertNotNull(processed, "TRANSFORMATION node should write processed_value to state");
        assertEquals(14, ((Number) processed).intValue(),
                "SPEL expression '#inputs[raw_value] * 2' with raw_value=7 should produce 14");
    }

    @Test
    void decisionNodeEvaluatesExpressionAndStoresRoute() {
        Map<String, Object> state = runAndCollectState(Map.of("raw_value", 7));
        assertEquals("high", state.get("category.route"),
                "DECISION node should evaluate 14 > 10 → 'high'");
        assertEquals(true, state.get("category.matched"),
                "DECISION node matched flag should be true");
    }

    @Test
    void highPathExecutesWhenValueAboveThreshold() {
        Map<String, Object> state = runAndCollectState(Map.of("raw_value", 7));

        assertEquals("Result is HIGH: 14", state.get("final_result"),
                "HIGH path TEMPLATE should produce 'Result is HIGH: 14'");

        // Confirm the LOW path transformation did NOT run
        assertFalse("Result is LOW: 14".equals(state.get("final_result")),
                "LOW path should not have executed");
    }

    @Test
    void lowPathExecutesWhenValueBelowThreshold() {
        // raw_value=3 → processed_value=6 → 6>10 is false → route='low'
        Map<String, Object> state = runAndCollectState(Map.of("raw_value", 3));

        assertEquals("low", state.get("category.route"),
                "DECISION node should evaluate 6 > 10 → 'low'");
        assertEquals("Result is LOW: 6", state.get("final_result"),
                "LOW path TEMPLATE should produce 'Result is LOW: 6'");

        // Confirm the HIGH path transformation did NOT run
        assertFalse("Result is HIGH: 6".equals(state.get("final_result")),
                "HIGH path should not have executed");
    }

    @Test
    void exactlyFourNodesExecutePerRun() {
        // Expected: TRIGGER, TRANS1, DECISION, one branch TRANS = 4 events with state deltas
        // (TRANS3 or TRANS2 skipped, depending on path)
        AtomicInteger nodeEventCount = new AtomicInteger(0);
        BaseAgent agent = factory.createWorkflowAgent(workflow);

        AgentRunner.runStreaming(agent, "validate", "test-user",
                        "session-" + UUID.randomUUID(), Map.of("raw_value", 7))
                .blockingForEach(event -> {
                    // Each WorkflowNodeAgent emits exactly one event per execution
                    if (!event.actions().stateDelta().isEmpty()
                            || (event.content().isPresent()
                                    && event.content().get().parts().isPresent())) {
                        nodeEventCount.incrementAndGet();
                    }
                });

        // 4 nodes should have emitted events: TRIGGER, TRANS1, DECISION, TRANS2
        // TRANS3 must have been skipped by GraphWorkflowAgent routing
        assertEquals(4, nodeEventCount.get(),
                "Exactly 4 nodes should execute (TRANS3 skipped via conditional routing)");
    }
}
