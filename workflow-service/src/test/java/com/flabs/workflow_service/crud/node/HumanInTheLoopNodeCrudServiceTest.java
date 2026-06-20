package com.flabs.workflow_service.crud.node;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.flabs.workflow_service.crud.support.CrudIntegrationTestSupport;
import com.flabs.workflow_service.node.domain.enums.AnswerType;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.domain.model.HumanInTheLoopNode;
import com.flabs.workflow_service.node.exceptions.NodeNotFoundException;

import jakarta.validation.ConstraintViolationException;

@SpringBootTest
class HumanInTheLoopNodeCrudServiceTest extends CrudIntegrationTestSupport {

    @Test
    void createFindUpdateDeleteHumanInTheLoopNode_happyPath() {
        var workflow = createWorkflow("hitl-workflow");
        var createRequest = nodeRequest(
                NodeType.HUMAN_IN_THE_LOOP_NODE,
                workflow.getId(),
                unique("hitl-node"),
                Map.of(
                        "userPrompt", "Approve this step",
                        "answerType", AnswerType.COMFRIMATION.name(),
                        "answerOptions", Map.of("acceptLabel", "Yes", "rejectLabel", "No"),
                        "timeoutSec", 60,
                        "timeoutAction", "DEFAULT",
                        "defaultAnswer", Map.of("approved", false),
                        "assignedRole", "reviewer",
                        "assignedUserId", UUID.randomUUID(),
                        "saveResponse", true));

        HumanInTheLoopNode created = (HumanInTheLoopNode) nodeService.createNode(createRequest);

        assertNotNull(created.getId());
        assertTrue(containsNode(created.getId(), nodeService.findAll()));
        assertTrue(containsNode(created.getId(), nodeService.getNodesByWorkflowId(workflow.getId())));

        HumanInTheLoopNode found = reloadNode(created.getId(), HumanInTheLoopNode.class);
        assertEquals("Approve this step", found.getUserPrompt());
        assertEquals(AnswerType.COMFRIMATION, found.getAnswerType());

        var updateRequest = nodeRequest(
                NodeType.HUMAN_IN_THE_LOOP_NODE,
                workflow.getId(),
                unique("hitl-node-updated"),
                Map.of(
                        "userPrompt", "Approve the updated step",
                        "answerType", AnswerType.COMFRIMATION.name(),
                        "answerOptions", Map.of("acceptLabel", "Approve", "rejectLabel", "Reject"),
                        "timeoutSec", 120,
                        "timeoutAction", "ESCALATE",
                        "defaultAnswer", Map.of("approved", true),
                        "assignedRole", "senior-reviewer",
                        "saveResponse", false));

        HumanInTheLoopNode updated = (HumanInTheLoopNode) nodeService.updateNode(created.getId(), updateRequest);

        assertEquals(created.getId(), updated.getId());
        assertEquals("Approve the updated step", reloadNode(created.getId(), HumanInTheLoopNode.class).getUserPrompt());

        nodeService.deleteNode(created.getId());

        assertThrows(NodeNotFoundException.class, () -> nodeService.findById(created.getId()));
    }

    @Test
    void createHumanInTheLoopNode_withNegativeTimeout_throwsConstraintViolationException() {
        var workflow = createWorkflow("hitl-invalid-workflow");
        var invalidRequest = nodeRequest(
                NodeType.HUMAN_IN_THE_LOOP_NODE,
                workflow.getId(),
                unique("hitl-node-invalid"),
                Map.of(
                        "userPrompt", "Approve this step",
                        "answerType", AnswerType.COMFRIMATION.name(),
                        "answerOptions", Map.of(),
                        "timeoutSec", -1,
                        "timeoutAction", "DEFAULT",
                        "defaultAnswer", Map.of(),
                        "assignedRole", "reviewer",
                        "saveResponse", true));

        assertThrows(ConstraintViolationException.class, () -> nodeService.createNode(invalidRequest));
    }

    @Test
    void createHumanInTheLoopNode_withBoundaryRoleLength_persistsAsEdgeCase() {
        var workflow = createWorkflow("hitl-edge-workflow");
        var edgeRequest = nodeRequest(
                NodeType.HUMAN_IN_THE_LOOP_NODE,
                workflow.getId(),
                unique("hitl-node-edge"),
                Map.of(
                        "userPrompt", "Edge approval",
                        "answerType", AnswerType.COMFRIMATION.name(),
                        "answerOptions", Map.of(),
                        "timeoutSec", 0,
                        "timeoutAction", "WAIT",
                        "defaultAnswer", Map.of(),
                        "assignedRole", "R".repeat(100),
                        "saveResponse", false));

        HumanInTheLoopNode created = (HumanInTheLoopNode) nodeService.createNode(edgeRequest);
        HumanInTheLoopNode reloaded = reloadNode(created.getId(), HumanInTheLoopNode.class);

        assertEquals(0.0f, reloaded.getTimeoutSec());
        assertEquals("R".repeat(100), reloaded.getAssignedRole());
    }
}
