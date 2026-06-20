package com.flabs.workflow_service.node.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flabs.workflow_service.node.domain.NodeFields;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.domain.model.AiNode;
import com.flabs.workflow_service.node.exceptions.InvalidNodeTypeException;
import com.flabs.workflow_service.node.exceptions.NodeNotFoundException;
import com.flabs.workflow_service.node.service.NodeService;
import com.flabs.workflow_service.shared.exceptions.GlobalExceptionHandler;
import com.flabs.workflow_service.workflow.exceptions.WorkflowNotFoundException;

@ExtendWith(MockitoExtension.class)
@DisplayName("NodeController")
class NodeControllerTest {

    @Mock
    private NodeService nodeService;

    @InjectMocks
    private NodeController nodeController;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    private static final UUID NODE_ID     = UUID.fromString("10000000-0000-0000-0000-000000000001");
    private static final UUID WORKFLOW_ID = UUID.fromString("20000000-0000-0000-0000-000000000001");
    private static final UUID MODEL_ID    = UUID.fromString("30000000-0000-0000-0000-000000000001");

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(nodeController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        objectMapper = new ObjectMapper().findAndRegisterModules();
    }

    private AiNode sampleAiNode() {
        NodeFields fields = new NodeFields("My AI Node", 10, 20, "AI node description", true, 30, 3, 5);
        AiNode node = new AiNode(
                fields,
                MODEL_ID,
                "You are a helpful assistant.",
                70, 90, 1024, 0, 0,
                null, false, false, false, "ai.output");
        node.setId(NODE_ID);
        return node;
    }

    private CreateNodeRequest sampleRequest() {
        return new CreateNodeRequest(
                NodeType.AI_NODE,
                "My AI Node",
                10, 20,
                "AI node description",
                true,
                30, 3, 5,
                WORKFLOW_ID,
                null);
    }

    @Nested
    @DisplayName("POST /nodes")
    class CreateNode {

        @Test
        @DisplayName("TC-NC-001: returns 201 and the created node on success")
        void happyPath() throws Exception {
            when(nodeService.createNode(any())).thenReturn(sampleAiNode());

            mockMvc.perform(post("/nodes")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(sampleRequest())))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(NODE_ID.toString()))
                    .andExpect(jsonPath("$.name").value("My AI Node"))
                    .andExpect(jsonPath("$.type").value("AI_NODE"))
                    .andExpect(jsonPath("$.enabled").value(true));
        }

        @Test
        @DisplayName("TC-NC-002: returns 400 INVALID_NODE_TYPE when service throws InvalidNodeTypeException")
        void invalidNodeType() throws Exception {
            doThrow(new InvalidNodeTypeException("Unknown node type: UNKNOWN"))
                    .when(nodeService).createNode(any());

            mockMvc.perform(post("/nodes")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(sampleRequest())))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value("INVALID_NODE_TYPE"))
                    .andExpect(jsonPath("$.status").value(400));
        }

        @Test
        @DisplayName("TC-NC-003: returns 404 WORKFLOW_NOT_FOUND when workflowId does not exist")
        void workflowNotFound() throws Exception {
            doThrow(new WorkflowNotFoundException("Workflow", WORKFLOW_ID))
                    .when(nodeService).createNode(any());

            mockMvc.perform(post("/nodes")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(sampleRequest())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errorCode").value("WORKFLOW_NOT_FOUND"))
                    .andExpect(jsonPath("$.status").value(404));
        }
    }

    @Nested
    @DisplayName("GET /nodes")
    class FindAll {

        @Test
        @DisplayName("TC-NC-004: returns 200 with list of all nodes")
        void returnsList() throws Exception {
            when(nodeService.findAll()).thenReturn(List.of(sampleAiNode(), sampleAiNode()));

            mockMvc.perform(get("/nodes"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(2))
                    .andExpect(jsonPath("$[0].type").value("AI_NODE"));
        }

        @Test
        @DisplayName("TC-NC-005: returns 200 with empty array when no nodes exist")
        void emptyList() throws Exception {
            when(nodeService.findAll()).thenReturn(List.of());

            mockMvc.perform(get("/nodes"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(0));
        }
    }

    @Nested
    @DisplayName("GET /nodes/{id}")
    class FindById {

        @Test
        @DisplayName("TC-NC-006: returns 200 and the node body when found")
        void found() throws Exception {
            when(nodeService.findById(NODE_ID)).thenReturn(sampleAiNode());

            mockMvc.perform(get("/nodes/{id}", NODE_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(NODE_ID.toString()))
                    .andExpect(jsonPath("$.name").value("My AI Node"))
                    .andExpect(jsonPath("$.positionX").value(10))
                    .andExpect(jsonPath("$.positionY").value(20));
        }

        @Test
        @DisplayName("TC-NC-007: returns 404 NODE_NOT_FOUND when node does not exist")
        void notFound() throws Exception {
            doThrow(new NodeNotFoundException("Node", NODE_ID))
                    .when(nodeService).findById(NODE_ID);

            mockMvc.perform(get("/nodes/{id}", NODE_ID))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errorCode").value("NODE_NOT_FOUND"))
                    .andExpect(jsonPath("$.status").value(404));
        }
    }

    @Nested
    @DisplayName("PUT /nodes/{id}")
    class UpdateNode {

        @Test
        @DisplayName("TC-NC-008: returns 200 and the updated node on success")
        void happyPath() throws Exception {
            when(nodeService.updateNode(eq(NODE_ID), any(CreateNodeRequest.class)))
                    .thenReturn(sampleAiNode());

            mockMvc.perform(put("/nodes/{id}", NODE_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(sampleRequest())))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(NODE_ID.toString()))
                    .andExpect(jsonPath("$.type").value("AI_NODE"));
        }

        @Test
        @DisplayName("TC-NC-009: returns 404 NODE_NOT_FOUND when node does not exist")
        void notFound() throws Exception {
            doThrow(new NodeNotFoundException("Node", NODE_ID))
                    .when(nodeService).updateNode(eq(NODE_ID), any(CreateNodeRequest.class));

            mockMvc.perform(put("/nodes/{id}", NODE_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(sampleRequest())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errorCode").value("NODE_NOT_FOUND"));
        }
    }

    @Nested
    @DisplayName("DELETE /nodes/{id}")
    class DeleteNode {

        @Test
        @DisplayName("TC-NC-010: returns 204 and calls service with the correct UUID")
        void happyPath() throws Exception {
            doNothing().when(nodeService).deleteNode(NODE_ID);

            mockMvc.perform(delete("/nodes/{id}", NODE_ID))
                    .andExpect(status().isNoContent());

            ArgumentCaptor<UUID> captor = ArgumentCaptor.forClass(UUID.class);
            verify(nodeService).deleteNode(captor.capture());
            assert NODE_ID.equals(captor.getValue());
        }

        @Test
        @DisplayName("TC-NC-011: returns 404 NODE_NOT_FOUND when node does not exist")
        void notFound() throws Exception {
            doThrow(new NodeNotFoundException("Node", NODE_ID))
                    .when(nodeService).deleteNode(NODE_ID);

            mockMvc.perform(delete("/nodes/{id}", NODE_ID))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errorCode").value("NODE_NOT_FOUND"));
        }
    }

    @Nested
    @DisplayName("GET /nodes/workflow/{workflowId}")
    class GetByWorkflowId {

        @Test
        @DisplayName("TC-NC-012: returns 200 with all nodes belonging to the workflow")
        void found() throws Exception {
            when(nodeService.getNodesByWorkflowId(WORKFLOW_ID))
                    .thenReturn(List.of(sampleAiNode(), sampleAiNode(), sampleAiNode()));

            mockMvc.perform(get("/nodes/workflow/{workflowId}", WORKFLOW_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(3));
        }

        @Test
        @DisplayName("TC-NC-013: returns 404 NODE_NOT_FOUND when no nodes belong to the workflow")
        void noNodesForWorkflow() throws Exception {
            doThrow(new NodeNotFoundException("Node", WORKFLOW_ID))
                    .when(nodeService).getNodesByWorkflowId(WORKFLOW_ID);

            mockMvc.perform(get("/nodes/workflow/{workflowId}", WORKFLOW_ID))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errorCode").value("NODE_NOT_FOUND"));
        }
    }
}
