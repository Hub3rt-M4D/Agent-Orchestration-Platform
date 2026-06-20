package com.flabs.workflow_service.shared.exceptions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Collections;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.flabs.workflow_service.node.exceptions.InvalidNodeTypeException;
import com.flabs.workflow_service.node.exceptions.NodeNotFoundException;
import com.flabs.workflow_service.workflow.exceptions.WorkflowNotFoundException;

import jakarta.validation.ConstraintViolationException;

@DisplayName("GlobalExceptionHandler")
class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    private static final UUID SAMPLE_ID = UUID.fromString("aaaaaaaa-0000-0000-0000-000000000000");

    @RestController
    @RequestMapping("/__test")
    static class ThrowingController {

        @GetMapping("/node-not-found")
        String throwNodeNotFound() {
            throw new NodeNotFoundException("Node", SAMPLE_ID);
        }

        @GetMapping("/workflow-not-found")
        String throwWorkflowNotFound() {
            throw new WorkflowNotFoundException("Workflow", SAMPLE_ID);
        }

        @GetMapping("/invalid-node-type")
        String throwInvalidNodeType() {
            throw new InvalidNodeTypeException("Unknown node type supplied");
        }

        @GetMapping("/constraint-violation")
        String throwConstraintViolation() {
            throw new ConstraintViolationException("nombre: must not be blank", Collections.emptySet());
        }
    }

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new ThrowingController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("TC-EH-001: NodeNotFoundException → 404 with NODE_NOT_FOUND error code")
    void nodeNotFoundException() throws Exception {
        mockMvc.perform(get("/__test/node-not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("NODE_NOT_FOUND"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @DisplayName("TC-EH-002: WorkflowNotFoundException → 404 with WORKFLOW_NOT_FOUND error code")
    void workflowNotFoundException() throws Exception {
        mockMvc.perform(get("/__test/workflow-not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("WORKFLOW_NOT_FOUND"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @DisplayName("TC-EH-003: InvalidNodeTypeException → 400 with INVALID_NODE_TYPE error code")
    void invalidNodeTypeException() throws Exception {
        mockMvc.perform(get("/__test/invalid-node-type"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_NODE_TYPE"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Unknown node type supplied"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @DisplayName("TC-EH-004: ConstraintViolationException → 400 with VALIDATION_ERROR error code")
    void constraintViolationException() throws Exception {
        mockMvc.perform(get("/__test/constraint-violation"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @DisplayName("TC-EH-005: NodeNotFoundException message contains the resource identifier")
    void nodeNotFoundMessageContainsId() throws Exception {
        mockMvc.perform(get("/__test/node-not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(
                        "Node with identifier '" + SAMPLE_ID + "' was not found"));
    }

    @Test
    @DisplayName("TC-EH-006: WorkflowNotFoundException message contains the resource identifier")
    void workflowNotFoundMessageContainsId() throws Exception {
        mockMvc.perform(get("/__test/workflow-not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(
                        "Workflow with identifier '" + SAMPLE_ID + "' was not found"));
    }
}
