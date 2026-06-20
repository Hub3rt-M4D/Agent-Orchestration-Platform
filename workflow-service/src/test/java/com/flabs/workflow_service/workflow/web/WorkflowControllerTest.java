package com.flabs.workflow_service.workflow.web;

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

import java.time.LocalDateTime;
import java.util.Collections;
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
import com.flabs.workflow_service.node.domain.enums.TriggerType;
import com.flabs.workflow_service.shared.exceptions.GlobalExceptionHandler;
import com.flabs.workflow_service.workflow.domain.Workflow;
import com.flabs.workflow_service.workflow.domain.enums.WorkflowStatus;
import com.flabs.workflow_service.workflow.exceptions.WorkflowNotFoundException;
import com.flabs.workflow_service.workflow.service.WorkflowService;

import jakarta.validation.ConstraintViolationException;

@ExtendWith(MockitoExtension.class)
@DisplayName("WorkflowController")
class WorkflowControllerTest {

    @Mock
    private WorkflowService workflowService;

    @InjectMocks
    private WorkflowController workflowController;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    private static final UUID WORKFLOW_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(workflowController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        objectMapper = new ObjectMapper().findAndRegisterModules();
    }

    private Workflow sampleWorkflow() {
        Workflow w = new Workflow();
        w.setId(WORKFLOW_ID);
        w.setNombre("Mi Workflow");
        w.setDescripcion("Descripción de prueba");
        w.setEstado(WorkflowStatus.DRAFT);
        w.setTriggerType(TriggerType.MANUAL);
        w.setVersion(1);
        w.setCreatedAt(LocalDateTime.of(2024, 1, 1, 0, 0));
        w.setUpdatedAt(LocalDateTime.of(2024, 1, 1, 0, 0));
        return w;
    }

    private CreateWorkflowRequest sampleRequest() {
        CreateWorkflowRequest req = new CreateWorkflowRequest();
        req.setNombre("Mi Workflow");
        req.setDescripcion("Descripción de prueba");
        req.setEstado(WorkflowStatus.DRAFT);
        req.setTriggerType(TriggerType.MANUAL);
        req.setVersion(1);
        return req;
    }

    @Nested
    @DisplayName("POST /workflows")
    class CreateWorkflow {

        @Test
        @DisplayName("TC-WC-001: returns 201 and the created workflow on success")
        void happyPath() throws Exception {
            when(workflowService.createWorkflow(any())).thenReturn(sampleWorkflow());

            mockMvc.perform(post("/workflows")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(sampleRequest())))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(WORKFLOW_ID.toString()))
                    .andExpect(jsonPath("$.nombre").value("Mi Workflow"))
                    .andExpect(jsonPath("$.estado").value("DRAFT"))
                    .andExpect(jsonPath("$.triggerType").value("MANUAL"));
        }

        @Test
        @DisplayName("TC-WC-002: returns 400 VALIDATION_ERROR when service throws ConstraintViolationException")
        void validationError() throws Exception {
            doThrow(new ConstraintViolationException("nombre: must not be blank", Collections.emptySet()))
                    .when(workflowService).createWorkflow(any());

            mockMvc.perform(post("/workflows")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(sampleRequest())))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"))
                    .andExpect(jsonPath("$.status").value(400));
        }
    }

    @Nested
    @DisplayName("GET /workflows")
    class FindAll {

        @Test
        @DisplayName("TC-WC-003: returns 200 with list of all workflows")
        void returnsList() throws Exception {
            Workflow w2 = sampleWorkflow();
            w2.setId(UUID.fromString("00000000-0000-0000-0000-000000000002"));
            w2.setNombre("Workflow 2");
            when(workflowService.findAll()).thenReturn(List.of(sampleWorkflow(), w2));

            mockMvc.perform(get("/workflows"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(2))
                    .andExpect(jsonPath("$[0].nombre").value("Mi Workflow"))
                    .andExpect(jsonPath("$[1].nombre").value("Workflow 2"));
        }

        @Test
        @DisplayName("TC-WC-004: returns 200 with empty array when no workflows exist")
        void emptyList() throws Exception {
            when(workflowService.findAll()).thenReturn(List.of());

            mockMvc.perform(get("/workflows"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(0));
        }
    }

    @Nested
    @DisplayName("GET /workflows/{id}")
    class FindById {

        @Test
        @DisplayName("TC-WC-005: returns 200 and the workflow body when found")
        void found() throws Exception {
            when(workflowService.findById(WORKFLOW_ID)).thenReturn(sampleWorkflow());

            mockMvc.perform(get("/workflows/{id}", WORKFLOW_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(WORKFLOW_ID.toString()))
                    .andExpect(jsonPath("$.nombre").value("Mi Workflow"))
                    .andExpect(jsonPath("$.version").value(1));
        }

        @Test
        @DisplayName("TC-WC-006: returns 404 WORKFLOW_NOT_FOUND when workflow does not exist")
        void notFound() throws Exception {
            doThrow(new WorkflowNotFoundException("Workflow", WORKFLOW_ID))
                    .when(workflowService).findById(WORKFLOW_ID);

            mockMvc.perform(get("/workflows/{id}", WORKFLOW_ID))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errorCode").value("WORKFLOW_NOT_FOUND"))
                    .andExpect(jsonPath("$.status").value(404));
        }
    }

    @Nested
    @DisplayName("PUT /workflows/{id}")
    class UpdateWorkflow {

        @Test
        @DisplayName("TC-WC-007: returns 200 and the updated workflow body on success")
        void happyPath() throws Exception {
            Workflow updated = sampleWorkflow();
            updated.setNombre("Updated Name");
            when(workflowService.updateWorkflow(eq(WORKFLOW_ID), any())).thenReturn(updated);

            CreateWorkflowRequest req = sampleRequest();
            req.setNombre("Updated Name");

            mockMvc.perform(put("/workflows/{id}", WORKFLOW_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.nombre").value("Updated Name"));
        }

        @Test
        @DisplayName("TC-WC-008: returns 404 WORKFLOW_NOT_FOUND when workflow does not exist")
        void notFound() throws Exception {
            doThrow(new WorkflowNotFoundException("Workflow", WORKFLOW_ID))
                    .when(workflowService).updateWorkflow(eq(WORKFLOW_ID), any());

            mockMvc.perform(put("/workflows/{id}", WORKFLOW_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(sampleRequest())))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errorCode").value("WORKFLOW_NOT_FOUND"));
        }
    }

    @Nested
    @DisplayName("DELETE /workflows/{id}")
    class DeleteWorkflow {

        @Test
        @DisplayName("TC-WC-009: returns 204 and calls service with the correct UUID")
        void happyPath() throws Exception {
            doNothing().when(workflowService).deleteWorkflow(WORKFLOW_ID);

            mockMvc.perform(delete("/workflows/{id}", WORKFLOW_ID))
                    .andExpect(status().isNoContent());

            ArgumentCaptor<UUID> captor = ArgumentCaptor.forClass(UUID.class);
            verify(workflowService).deleteWorkflow(captor.capture());
            assert WORKFLOW_ID.equals(captor.getValue());
        }

        @Test
        @DisplayName("TC-WC-010: returns 404 WORKFLOW_NOT_FOUND when workflow does not exist")
        void notFound() throws Exception {
            doThrow(new WorkflowNotFoundException("Workflow", WORKFLOW_ID))
                    .when(workflowService).deleteWorkflow(WORKFLOW_ID);

            mockMvc.perform(delete("/workflows/{id}", WORKFLOW_ID))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.errorCode").value("WORKFLOW_NOT_FOUND"));
        }
    }
}
