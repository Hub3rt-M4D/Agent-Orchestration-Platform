package com.flabs.workflow_service.crud.node;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.flabs.workflow_service.crud.support.CrudIntegrationTestSupport;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.domain.model.DecisionNode;
import com.flabs.workflow_service.node.exceptions.NodeNotFoundException;

import jakarta.validation.ConstraintViolationException;

@SpringBootTest
class DecisionNodeCrudServiceTest extends CrudIntegrationTestSupport {

    @Test
    void createFindUpdateDeleteDecisionNode_happyPath() {
        var workflow = createWorkflow("decision-workflow");
        var createRequest = nodeRequest(
                NodeType.DECISION_NODE,
                workflow.getId(),
                unique("decision-node"),
                Map.of("expression", "input.approved == true", "mode", "BOOLEAN"));

        DecisionNode created = (DecisionNode) nodeService.createNode(createRequest);

        assertNotNull(created.getId());
        assertTrue(containsNode(created.getId(), nodeService.findAll()));
        assertTrue(containsNode(created.getId(), nodeService.getNodesByWorkflowId(workflow.getId())));

        DecisionNode found = reloadNode(created.getId(), DecisionNode.class);
        assertEquals("input.approved == true", found.getExpression());
        assertEquals("BOOLEAN", found.getMode());

        var updateRequest = nodeRequest(
                NodeType.DECISION_NODE,
                workflow.getId(),
                unique("decision-node-updated"),
                Map.of("expression", "input.score > 80", "mode", "RULE"));

        DecisionNode updated = (DecisionNode) nodeService.updateNode(created.getId(), updateRequest);

        assertEquals(created.getId(), updated.getId());
        assertEquals("input.score > 80", reloadNode(created.getId(), DecisionNode.class).getExpression());

        nodeService.deleteNode(created.getId());

        assertThrows(NodeNotFoundException.class, () -> nodeService.findById(created.getId()));
    }

    @Test
    void createDecisionNode_withBlankExpression_throwsConstraintViolationException() {
        var workflow = createWorkflow("decision-invalid-workflow");
        var invalidRequest = nodeRequest(
                NodeType.DECISION_NODE,
                workflow.getId(),
                unique("decision-node-invalid"),
                Map.of("expression", "", "mode", "BOOLEAN"));

        assertThrows(ConstraintViolationException.class, () -> nodeService.createNode(invalidRequest));
    }

    @Test
    void createDecisionNode_withMinimumFieldLengths_persistsAsEdgeCase() {
        var workflow = createWorkflow("decision-edge-workflow");
        var edgeRequest = nodeRequest(
                NodeType.DECISION_NODE,
                workflow.getId(),
                unique("decision-node-edge"),
                Map.of("expression", "x", "mode", "AB"));

        DecisionNode created = (DecisionNode) nodeService.createNode(edgeRequest);
        DecisionNode reloaded = reloadNode(created.getId(), DecisionNode.class);

        assertEquals("x", reloaded.getExpression());
        assertEquals("AB", reloaded.getMode());
    }
}
