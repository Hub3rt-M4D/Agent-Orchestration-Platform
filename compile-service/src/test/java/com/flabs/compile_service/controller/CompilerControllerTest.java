package com.flabs.compile_service.controller;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.flabs.compile_service.compiler.node.NodeCompiler;
import com.flabs.compile_service.compiler.workflow.WorkflowCompiler;
import com.flabs.compile_service.model.AdkLlmNode;
import com.flabs.compile_service.model.compiled.CompiledWorkflow;

@ExtendWith(MockitoExtension.class)
@DisplayName("CompilerController")
class CompilerControllerTest {

    @Mock
    private WorkflowCompiler workflowCompiler;

    @Mock
    private NodeCompiler nodeCompiler;

    private MockMvc mockMvc;

    private static final UUID WORKFLOW_ID = UUID.fromString("aaaaaaaa-0000-0000-0000-000000000001");
    private static final UUID NODE_ID = UUID.fromString("bbbbbbbb-0000-0000-0000-000000000001");

    @BeforeEach
    void setUp() {
        // Explicit construction guarantees the mocks are the exact instances injected
        CompilerController controller = new CompilerController(workflowCompiler, nodeCompiler);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    private CompiledWorkflow sampleCompiledWorkflow(UUID workflowId) {
        return new CompiledWorkflow(
                UUID.randomUUID(),
                workflowId,
                1,
                "compile-service.v1",
                "compiled-workflow.v1",
                "abc123",
                UUID.randomUUID(),
                Map.of("triggerType", "MANUAL"),
                List.of(),
                List.of(),
                List.of());
    }

    private AdkLlmNode sampleAdkNode(String name) {
        AdkLlmNode node = new AdkLlmNode();
        node.setName(name);
        node.setModel("gemini-2.5-flash");
        node.setInstructions("You are an assistant.");
        node.setTemperature(70);
        node.setTopP(90);
        node.setMaxTokens(1024);
        return node;
    }

    @Nested
    @DisplayName("GET /compile/workflow/{workflowId}")
    class CompileWorkflow {

        @Test
        @DisplayName("TC-CC-001: returns 200 with CompiledWorkflow on success")
        void happyPath() throws Exception {
            when(workflowCompiler.compile(WORKFLOW_ID)).thenReturn(sampleCompiledWorkflow(WORKFLOW_ID));

            mockMvc.perform(get("/compile/workflow/{id}", WORKFLOW_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.workflowId").value(WORKFLOW_ID.toString()))
                    .andExpect(jsonPath("$.compilerVersion").value("compile-service.v1"))
                    .andExpect(jsonPath("$.contractVersion").value("compiled-workflow.v1"))
                    .andExpect(jsonPath("$.trigger.triggerType").value("MANUAL"));
        }

        @Test
        @DisplayName("TC-CC-002: propagates RuntimeException when workflow is not found")
        void workflowNotFound() {
            doThrow(new RuntimeException("Workflow not found: " + WORKFLOW_ID))
                    .when(workflowCompiler).compile(WORKFLOW_ID);

            // Spring 6 propagates unhandled exceptions out of perform() — no 500 mapping
            // without a handler
            assertThrows(Exception.class, () -> mockMvc.perform(get("/compile/workflow/{id}", WORKFLOW_ID)));
        }
    }

    @Nested
    @DisplayName("GET /compile/node/{nodeId}")
    class CompileNode {

        @Test
        @DisplayName("TC-CC-003: returns 200 with AdkLlmNode on success")
        void happyPath() throws Exception {
            when(nodeCompiler.compile(NODE_ID)).thenReturn(sampleAdkNode("my-ai-node"));

            mockMvc.perform(get("/compile/node/{id}", NODE_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("my-ai-node"))
                    .andExpect(jsonPath("$.model").value("gemini-2.5-flash"))
                    .andExpect(jsonPath("$.instructions").value("You are an assistant."))
                    .andExpect(jsonPath("$.temperature").value(70))
                    .andExpect(jsonPath("$.maxTokens").value(1024));
        }

        @Test
        @DisplayName("TC-CC-004: propagates UnsupportedOperationException for unsupported node type")
        void unsupportedNodeType() {
            doThrow(new UnsupportedOperationException("Unsupported node type: CODE_NODE"))
                    .when(nodeCompiler).compile(NODE_ID);

            // Spring 6 propagates unhandled exceptions out of perform() — no 500 mapping
            // without a handler
            assertThrows(Exception.class, () -> mockMvc.perform(get("/compile/node/{id}", NODE_ID)));
        }
    }
}
