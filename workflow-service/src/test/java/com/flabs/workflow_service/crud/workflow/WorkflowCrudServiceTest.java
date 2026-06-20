package com.flabs.workflow_service.crud.workflow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.flabs.workflow_service.crud.support.CrudIntegrationTestSupport;
import com.flabs.workflow_service.node.domain.enums.CodingLaguageEnum;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.domain.enums.TriggerType;
import com.flabs.workflow_service.node.exceptions.NodeNotFoundException;
import com.flabs.workflow_service.workflow.domain.Workflow;
import com.flabs.workflow_service.workflow.domain.enums.WorkflowStatus;
import com.flabs.workflow_service.workflow.exceptions.WorkflowNotFoundException;

import jakarta.validation.ConstraintViolationException;

@SpringBootTest
class WorkflowCrudServiceTest extends CrudIntegrationTestSupport {

    @Test
    void createFindUpdateDeleteWorkflow_happyPath() {
        Workflow created = workflowService.createWorkflow(workflowRequest(unique("workflow-happy")));

        assertNotNull(created.getId());
        assertEquals(WorkflowStatus.DRAFT, created.getEstado());
        assertEquals(TriggerType.WEBHOOK, created.getTriggerType());
        assertTrue(containsWorkflow(created.getId(), workflowService.findAll()));

        Workflow found = reloadWorkflow(created.getId());
        assertEquals(created.getNombre(), found.getNombre());
        assertNotNull(found.getCreatedAt());
        assertNotNull(found.getUpdatedAt());

        var updateRequest = workflowRequest(
                unique("workflow-updated"),
                "updated workflow description",
                2,
                WorkflowStatus.ACTIVE,
                TriggerType.MANUAL,
                null,
                "secret-456",
                java.util.Map.of("entry", List.of("exit")));

        Workflow updated = workflowService.updateWorkflow(created.getId(), updateRequest);

        assertEquals(created.getId(), updated.getId());
        assertEquals("updated workflow description", updated.getDescripcion());
        assertEquals(WorkflowStatus.ACTIVE, updated.getEstado());
        assertEquals(TriggerType.MANUAL, updated.getTriggerType());

        workflowService.deleteWorkflow(created.getId());

        assertThrows(WorkflowNotFoundException.class, () -> workflowService.findById(created.getId()));
    }

    @Test
    void createWorkflow_withBlankName_throwsConstraintViolationException() {
        var invalidRequest = workflowRequest("workflow-invalid");
        invalidRequest.setNombre("  ");

        assertThrows(ConstraintViolationException.class, () -> workflowService.createWorkflow(invalidRequest));
    }

    @Test
    void findById_withLinkedNodes_returnsNodeIdsAsEdgeCase() {
        Workflow workflow = createWorkflow("workflow-with-nodes");
        var firstNode = nodeService.createNode(nodeRequest(
                NodeType.CODE_NODE,
                workflow.getId(),
                unique("workflow-edge-code"),
                java.util.Map.of(
                        "language", CodingLaguageEnum.JAVA.getValue(),
                        "content", "System.out.println(\"edge\");")));
        var secondNode = nodeService.createNode(nodeRequest(
                NodeType.TRIGGER_NODE,
                workflow.getId(),
                unique("workflow-edge-trigger"),
                java.util.Map.of("triggerType", TriggerType.MANUAL.name(), "configuration", java.util.Map.of())));

        Workflow reloaded = reloadWorkflow(workflow.getId());

        assertNotNull(reloaded.getNodeIds());
        assertTrue(reloaded.getNodeIds().contains(firstNode.getId()));
        assertTrue(reloaded.getNodeIds().contains(secondNode.getId()));

        nodeService.deleteNode(firstNode.getId());
        nodeService.deleteNode(secondNode.getId());

        assertThrows(NodeNotFoundException.class, () -> nodeService.getNodesByWorkflowId(workflow.getId()));
    }
}
