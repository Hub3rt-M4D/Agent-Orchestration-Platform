package com.flabs.compile_service.compiler.node;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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

import com.flabs.compile_service.config.CompilerProperties;
import com.flabs.compile_service.model.AdkLlmNode;
import com.flabs.compile_service.model.LlmModelResponse;
import com.flabs.compile_service.model.NodeResponse;
import com.flabs.compile_service.model.NodeType;
import com.flabs.compile_service.model.compiled.CompiledNode;
import com.flabs.compile_service.model.compiled.CompiledNodeType;
import com.flabs.compile_service.proxy.WorkflowServiceProxy;

@ExtendWith(MockitoExtension.class)
@DisplayName("NodeCompiler")
class NodeCompilerTest {

    @Mock
    private WorkflowServiceProxy proxy;

    private NodeCompiler compiler;

    @BeforeEach
    void setUp() {
        compiler = new NodeCompiler(proxy, compilerProperties());
    }

    // -------------------------------------------------------------------------
    // Test data helpers
    // -------------------------------------------------------------------------

    private NodeResponse makeNode(UUID id, NodeType type) {
        NodeResponse n = new NodeResponse();
        n.setId(id);
        n.setType(type);
        n.setName(type.name().toLowerCase());
        n.setDescription("desc-" + type.name());
        n.setEnabled(true);
        n.setTimeout(30);
        n.setMaxRetries(3);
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

    // -------------------------------------------------------------------------
    // Group A — compile(UUID) via proxy
    // -------------------------------------------------------------------------

    @Nested
    @DisplayName("compile(UUID nodeId) via proxy")
    class CompileViaProxy {

        @Test
        @DisplayName("TC-NC-001: AI_NODE returns AdkLlmNode with correct fields")
        void aiNodeReturnsAdkLlmNode() {
            UUID nodeId = UUID.randomUUID();
            NodeResponse node = makeNode(nodeId, NodeType.AI_NODE);
            node.setExtra("promptTemplate", "You are an assistant.");
            node.setExtra("temperature", 70);
            node.setExtra("topP", 90);
            node.setExtra("maxTokens", 512);
            when(proxy.findByNodeId(nodeId)).thenReturn(ResponseEntity.ok(node));

            AdkLlmNode result = compiler.compile(nodeId);

            assertEquals(node.getName(), result.getName());
            assertEquals("gemini-2.5-flash", result.getModel());
            assertEquals("You are an assistant.", result.getInstructions());
            assertEquals(70, result.getTemperature());
            assertEquals(90, result.getTopP());
            assertEquals(512, result.getMaxTokens());
        }

        @Test
        @DisplayName("TC-NC-001b: AI_NODE resolves catalog modelId into provider model")
        void aiNodeResolvesCatalogModel() {
            UUID nodeId = UUID.randomUUID();
            UUID modelId = UUID.randomUUID();
            NodeResponse node = makeNode(nodeId, NodeType.AI_NODE);
            node.setExtra("modelId", modelId.toString());
            node.setExtra("promptTemplate", "Use the selected model.");
            when(proxy.findByNodeId(nodeId)).thenReturn(ResponseEntity.ok(node));
            when(proxy.findLlmModelById(modelId)).thenReturn(ResponseEntity.ok(new LlmModelResponse(
                    modelId,
                    "GPT 4.1 Mini",
                    "OPENAI",
                    "gpt-4.1-mini",
                    "",
                    null,
                    null,
                    true,
                    true,
                    "ACTIVE")));

            AdkLlmNode result = compiler.compile(nodeId);

            assertEquals("gpt-4.1-mini", result.getModel());
        }

        @Test
        @DisplayName("TC-NC-002: non-AI_NODE throws UnsupportedOperationException")
        void nonAiNodeThrowsUnsupported() {
            UUID nodeId = UUID.randomUUID();
            NodeResponse node = makeNode(nodeId, NodeType.CODE_NODE);
            node.setExtra("language", "PYTHON");
            when(proxy.findByNodeId(nodeId)).thenReturn(ResponseEntity.ok(node));

            assertThrows(UnsupportedOperationException.class, () -> compiler.compile(nodeId));
        }

        @Test
        @DisplayName("TC-NC-003: null body from proxy throws RuntimeException")
        void nullBodyThrowsRuntimeException() {
            UUID nodeId = UUID.randomUUID();
            when(proxy.findByNodeId(nodeId)).thenReturn(ResponseEntity.ok(null));

            RuntimeException ex = assertThrows(RuntimeException.class, () -> compiler.compile(nodeId));
            assertTrue(ex.getMessage().contains("Unable to load node"));
        }
    }

    // -------------------------------------------------------------------------
    // Group B — compileForExecution(NodeResponse) — one test per NodeType
    // -------------------------------------------------------------------------

    @Nested
    @DisplayName("compileForExecution(NodeResponse) — base fields")
    class BaseFields {

        @Test
        @DisplayName("TC-NC-B: base fields mapped correctly for any node type")
        void baseFieldsAreMapped() {
            UUID nodeId = UUID.randomUUID();
            NodeResponse node = makeNode(nodeId, NodeType.AI_NODE);
            node.setExtra("promptTemplate", "hello");

            CompiledNode result = compiler.compileForExecution(node);

            assertEquals(nodeId, result.id());
            assertEquals("ai_node", result.name());
            assertEquals(CompiledNodeType.AI_NODE, result.type());
            assertTrue(result.enabled());
            assertEquals(30_000L, result.timeoutMs());
            assertEquals(3, result.retryPolicy().maxRetries());
            assertEquals(5_000L, result.retryPolicy().retryDelayMs());
        }
    }

    @Nested
    @DisplayName("compileForExecution — AI_NODE spec")
    class AiNodeSpec {

        @Test
        @DisplayName("TC-NC-004: spec contains model, instructions, and numeric fields")
        void specFields() {
            UUID nodeId = UUID.randomUUID();
            NodeResponse node = makeNode(nodeId, NodeType.AI_NODE);
            node.setExtra("promptTemplate", "Be helpful.");
            node.setExtra("temperature", 80);
            node.setExtra("topP", 95);
            node.setExtra("maxTokens", 2048);

            CompiledNode result = compiler.compileForExecution(node);
            Map<String, Object> spec = result.spec();

            assertEquals("gemini-2.5-flash", spec.get("model"));
            assertEquals("Be helpful.", spec.get("instructions"));
            assertEquals(80, spec.get("temperature"));
            assertEquals(95, spec.get("topP"));
            assertEquals(2048, spec.get("maxTokens"));
            assertEquals("llm." + nodeId + ".output", spec.get("outputKey"));
        }

        @Test
        @DisplayName("TC-NC-005: missing extra fields use defaults (temperature=0, topP=0, maxTokens=0)")
        void defaultsWhenExtraAbsent() {
            NodeResponse node = makeNode(UUID.randomUUID(), NodeType.AI_NODE);
            // no extra fields set

            CompiledNode result = compiler.compileForExecution(node);
            Map<String, Object> spec = result.spec();

            assertEquals(0, spec.get("temperature"));
            assertEquals(0, spec.get("topP"));
            assertEquals(0, spec.get("maxTokens"));
        }
    }

    @Nested
    @DisplayName("compileForExecution — CODE_NODE spec")
    class CodeNodeSpec {

        @Test
        @DisplayName("TC-NC-006: spec contains language, content, sandboxPolicy, and outputKey")
        void specFields() {
            UUID nodeId = UUID.randomUUID();
            NodeResponse node = makeNode(nodeId, NodeType.CODE_NODE);
            node.setExtra("language", "PYTHON");
            node.setExtra("content", "print('hello')");
            node.setExtra("outputKey", "myOutput");

            CompiledNode result = compiler.compileForExecution(node);
            Map<String, Object> spec = result.spec();

            assertEquals("PYTHON", spec.get("language"));
            assertEquals("print('hello')", spec.get("content"));
            assertNotNull(spec.get("sandboxPolicy"));
            assertEquals("myOutput", spec.get("outputKey"));
        }
    }

    @Nested
    @DisplayName("compileForExecution — DECISION_NODE spec")
    class DecisionNodeSpec {

        @Test
        @DisplayName("TC-NC-007: spec contains expression, mode, resultKey with default")
        void specFields() {
            UUID nodeId = UUID.randomUUID();
            NodeResponse node = makeNode(nodeId, NodeType.DECISION_NODE);
            node.setExtra("expression", "$.score > 0.5");
            node.setExtra("mode", "binary");

            CompiledNode result = compiler.compileForExecution(node);
            Map<String, Object> spec = result.spec();

            assertEquals("$.score > 0.5", spec.get("expression"));
            assertEquals("binary", spec.get("mode"));
            assertEquals("decision." + nodeId, spec.get("resultKey"));
        }
    }

    @Nested
    @DisplayName("compileForExecution — HUMAN_IN_THE_LOOP_NODE spec")
    class HumanInTheLoopSpec {

        @Test
        @DisplayName("TC-NC-008: spec contains userPrompt, answerType, timeoutSec, and outputKey default")
        void specFields() {
            UUID nodeId = UUID.randomUUID();
            NodeResponse node = makeNode(nodeId, NodeType.HUMAN_IN_THE_LOOP_NODE);
            node.setExtra("userPrompt", "Please review and approve.");
            node.setExtra("answerType", "YES_NO");
            node.setExtra("timeoutSec", 300.0f);

            CompiledNode result = compiler.compileForExecution(node);
            Map<String, Object> spec = result.spec();

            assertEquals("Please review and approve.", spec.get("userPrompt"));
            assertEquals("YES_NO", spec.get("answerType"));
            assertEquals("human." + nodeId + ".answer", spec.get("outputKey"));
        }
    }

    @Nested
    @DisplayName("compileForExecution — PARALLEL_EXECUTION_NODE spec")
    class ParallelExecutionNodeSpec {

        @Test
        @DisplayName("TC-NC-009: spec contains executionNodes UUID list and default mergeStrategy")
        void specFields() {
            UUID nodeId = UUID.randomUUID();
            UUID child1 = UUID.randomUUID();
            UUID child2 = UUID.randomUUID();
            NodeResponse node = makeNode(nodeId, NodeType.PARALLEL_EXECUTION_NODE);
            node.setExtra("executionNodes", List.of(child1.toString(), child2.toString()));

            CompiledNode result = compiler.compileForExecution(node);
            Map<String, Object> spec = result.spec();

            @SuppressWarnings("unchecked")
            List<UUID> execNodes = (List<UUID>) spec.get("executionNodes");
            assertEquals(List.of(child1, child2), execNodes);
            assertEquals("shared_state", spec.get("mergeStrategy"));
        }
    }

    @Nested
    @DisplayName("compileForExecution — RAG_NODE spec")
    class RagNodeSpec {

        @Test
        @DisplayName("TC-NC-010: spec contains topK, similarityThreshold, and default output/query keys")
        void specFields() {
            UUID nodeId = UUID.randomUUID();
            NodeResponse node = makeNode(nodeId, NodeType.RAG_NODE);
            node.setExtra("topK", 5);
            node.setExtra("similarityThreshold", 80);

            CompiledNode result = compiler.compileForExecution(node);
            Map<String, Object> spec = result.spec();

            assertEquals(5, spec.get("topK"));
            assertEquals(80, spec.get("similarityThreshold"));
            assertEquals("rag." + nodeId + ".query", spec.get("queryKey"));
            assertEquals("rag." + nodeId + ".output", spec.get("outputKey"));
        }
    }

    @Nested
    @DisplayName("compileForExecution — INTERNAL_TOOL_NODE spec")
    class ToolNodeSpec {

        @Test
        @DisplayName("TC-NC-011: spec contains application, toolName, mappings, default outputKey")
        void specFields() {
            UUID nodeId = UUID.randomUUID();
            NodeResponse node = makeNode(nodeId, NodeType.INTERNAL_TOOL_NODE);
            node.setExtra("application", "GITLAB");
            node.setExtra("toolName", "get_file_contents");
            node.setExtra("inputMapping", Map.of("x", "$.input.x"));
            node.setExtra("outputMapping", Map.of("result", "$.tool.result"));

            CompiledNode result = compiler.compileForExecution(node);
            Map<String, Object> spec = result.spec();

            assertEquals("GITLAB", spec.get("application"));
            assertEquals("get_file_contents", spec.get("toolName"));
            assertNotNull(spec.get("inputMapping"));
            assertNotNull(spec.get("outputMapping"));
            assertEquals("tool." + nodeId + ".output", spec.get("outputKey"));
        }
    }

    @Nested
    @DisplayName("compileForExecution — TRANSFORMATION_NODE spec")
    class TransformationNodeSpec {

        @Test
        @DisplayName("TC-NC-012: spec contains transformationType, expression, schemas, default outputKey")
        void specFields() {
            UUID nodeId = UUID.randomUUID();
            NodeResponse node = makeNode(nodeId, NodeType.TRANSFORMATION_NODE);
            node.setExtra("transformationType", "MAP_FIELDS");
            node.setExtra("expression", "$.input");
            node.setExtra("inputSchema", Map.of("field1", "value1"));

            CompiledNode result = compiler.compileForExecution(node);
            Map<String, Object> spec = result.spec();

            assertEquals("MAP_FIELDS", spec.get("transformationType"));
            assertEquals("$.input", spec.get("expression"));
            assertNotNull(spec.get("inputSchema"));
            assertEquals("transformation." + nodeId + ".output", spec.get("outputKey"));
        }
    }

    @Nested
    @DisplayName("compileForExecution — TRIGGER_NODE spec")
    class TriggerNodeSpec {

        @Test
        @DisplayName("TC-NC-013: spec uses 'configuration' key when present")
        void configurationKey() {
            UUID nodeId = UUID.randomUUID();
            NodeResponse node = makeNode(nodeId, NodeType.TRIGGER_NODE);
            node.setExtra("triggerType", "WEBHOOK");
            node.setExtra("configuration", Map.of("url", "/hook"));

            CompiledNode result = compiler.compileForExecution(node);
            Map<String, Object> spec = result.spec();

            assertEquals("WEBHOOK", spec.get("triggerType"));
            assertNotNull(spec.get("configuration"));
            assertEquals("trigger.payload", spec.get("payloadKey"));
        }

        @Test
        @DisplayName("TC-NC-014: spec falls back to 'config' key when 'configuration' absent")
        void configFallback() {
            UUID nodeId = UUID.randomUUID();
            NodeResponse node = makeNode(nodeId, NodeType.TRIGGER_NODE);
            node.setExtra("triggerType", "CRON");
            node.setExtra("config", Map.of("cron", "0 9 * * MON"));

            CompiledNode result = compiler.compileForExecution(node);
            Map<String, Object> spec = result.spec();

            assertNotNull(spec.get("configuration"));
        }
    }

    @Nested
    @DisplayName("compileForExecution — WORKFLOWAGENT_NODE spec")
    class WorkflowAgentNodeSpec {

        @Test
        @DisplayName("TC-NC-015: spec is an empty map")
        void emptySpec() {
            NodeResponse node = makeNode(UUID.randomUUID(), NodeType.WORKFLOWAGENT_NODE);

            CompiledNode result = compiler.compileForExecution(node);

            assertTrue(result.spec().isEmpty());
        }
    }

    // -------------------------------------------------------------------------
    // Boundary / helper behaviour
    // -------------------------------------------------------------------------

    @Nested
    @DisplayName("Boundary conditions")
    class BoundaryConditions {

        @Test
        @DisplayName("TC-NC-016: timeout = 0 → timeoutMs = 0")
        void zeroTimeoutStaysZero() {
            NodeResponse node = makeNode(UUID.randomUUID(), NodeType.AI_NODE);
            node.setTimeout(0);

            CompiledNode result = compiler.compileForExecution(node);

            assertEquals(0L, result.timeoutMs());
        }

        @Test
        @DisplayName("TC-NC-017: timeout = 30 → timeoutMs = 30000")
        void positiveTimeoutConverted() {
            NodeResponse node = makeNode(UUID.randomUUID(), NodeType.AI_NODE);
            node.setTimeout(30);

            CompiledNode result = compiler.compileForExecution(node);

            assertEquals(30_000L, result.timeoutMs());
        }

        @Test
        @DisplayName("TC-NC-018: timeout = -1 → timeoutMs = 0 (negative clamped)")
        void negativeTimeoutClampedToZero() {
            NodeResponse node = makeNode(UUID.randomUUID(), NodeType.AI_NODE);
            node.setTimeout(-1);

            CompiledNode result = compiler.compileForExecution(node);

            assertEquals(0L, result.timeoutMs());
        }

        @Test
        @DisplayName("TC-NC-019: temperature as String is parsed to int")
        void temperatureAsStringParsed() {
            NodeResponse node = makeNode(UUID.randomUUID(), NodeType.AI_NODE);
            node.setExtra("temperature", "75");

            CompiledNode result = compiler.compileForExecution(node);

            assertEquals(75, result.spec().get("temperature"));
        }

        @Test
        @DisplayName("TC-NC-020: missing temperature defaults to 0")
        void missingTemperatureDefaultsToZero() {
            NodeResponse node = makeNode(UUID.randomUUID(), NodeType.AI_NODE);
            // temperature not set

            CompiledNode result = compiler.compileForExecution(node);

            assertEquals(0, result.spec().get("temperature"));
        }

        @Test
        @DisplayName("TC-NC-021: executionNodes as string UUIDs are parsed to UUID list")
        void executionNodesStringsParsedToUuids() {
            UUID nodeId = UUID.randomUUID();
            UUID child = UUID.randomUUID();
            NodeResponse node = makeNode(nodeId, NodeType.PARALLEL_EXECUTION_NODE);
            node.setExtra("executionNodes", List.of(child.toString()));

            CompiledNode result = compiler.compileForExecution(node);

            @SuppressWarnings("unchecked")
            List<UUID> execNodes = (List<UUID>) result.spec().get("executionNodes");
            assertEquals(List.of(child), execNodes);
        }

        @Test
        @DisplayName("TC-NC-022: null extra value is excluded from spec map")
        void nullExtraValueExcludedFromSpec() {
            // reranker is a nullable field in RAG_NODE — test via RAG instead
            NodeResponse ragNode = makeNode(UUID.randomUUID(), NodeType.RAG_NODE);
            // reranker not set → should be absent from spec (null values dropped)
            CompiledNode ragResult = compiler.compileForExecution(ragNode);
            assertFalse(ragResult.spec().containsKey("reranker"));
        }
    }
}
