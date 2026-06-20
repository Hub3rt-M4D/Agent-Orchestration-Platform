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
import com.flabs.workflow_service.node.domain.enums.TransformationType;
import com.flabs.workflow_service.node.domain.model.TransformationNode;
import com.flabs.workflow_service.node.exceptions.NodeNotFoundException;

@SpringBootTest
class TransformationNodeCrudServiceTest extends CrudIntegrationTestSupport {

    @Test
    void createFindUpdateDeleteTransformationNode_happyPath() {
        var workflow = createWorkflow("transformation-workflow");
        var createRequest = nodeRequest(
                NodeType.TRANSFORMATION_NODE,
                workflow.getId(),
                unique("transformation-node"),
                Map.of(
                        "transformationType", TransformationType.MAP_FIELDS.name(),
                        "expression", "{ fullName: input.firstName + ' ' + input.lastName }",
                        "inputSchema", Map.of("type", "object"),
                        "outputSchema", Map.of("type", "object")));

        TransformationNode created = (TransformationNode) nodeService.createNode(createRequest);

        assertNotNull(created.getId());
        assertTrue(containsNode(created.getId(), nodeService.findAll()));
        assertTrue(containsNode(created.getId(), nodeService.getNodesByWorkflowId(workflow.getId())));

        TransformationNode found = reloadNode(created.getId(), TransformationNode.class);
        assertEquals(TransformationType.MAP_FIELDS, found.getTransformationType());

        var updateRequest = nodeRequest(
                NodeType.TRANSFORMATION_NODE,
                workflow.getId(),
                unique("transformation-node-updated"),
                Map.of(
                        "transformationType", TransformationType.NORMALIZE.name(),
                        "expression", "normalize(input.value)",
                        "inputSchema", Map.of("type", "string"),
                        "outputSchema", Map.of("type", "string")));

        TransformationNode updated = (TransformationNode) nodeService.updateNode(created.getId(), updateRequest);

        assertEquals(created.getId(), updated.getId());
        assertEquals(TransformationType.NORMALIZE, reloadNode(created.getId(), TransformationNode.class).getTransformationType());

        nodeService.deleteNode(created.getId());

        assertThrows(NodeNotFoundException.class, () -> nodeService.findById(created.getId()));
    }

    @Test
    void createTransformationNode_withBlankExpression_throwsIllegalArgumentException() {
        var workflow = createWorkflow("transformation-invalid-workflow");
        var invalidRequest = nodeRequest(
                NodeType.TRANSFORMATION_NODE,
                workflow.getId(),
                unique("transformation-node-invalid"),
                Map.of(
                        "transformationType", TransformationType.ENRICH.name(),
                        "expression", "  ",
                        "inputSchema", Map.of(),
                        "outputSchema", Map.of()));

        assertThrows(IllegalArgumentException.class, () -> nodeService.createNode(invalidRequest));
    }

    @Test
    void createTransformationNode_withSmallValidPayload_persistsAsEdgeCase() {
        var workflow = createWorkflow("transformation-edge-workflow");
        var edgeRequest = nodeRequest(
                NodeType.TRANSFORMATION_NODE,
                workflow.getId(),
                unique("transformation-node-edge"),
                Map.of(
                        "transformationType", TransformationType.VALIDATE_SCHEMA.name(),
                        "expression", "x",
                        "inputSchema", Map.of(),
                        "outputSchema", Map.of()));

        TransformationNode created = (TransformationNode) nodeService.createNode(edgeRequest);
        TransformationNode reloaded = reloadNode(created.getId(), TransformationNode.class);

        assertEquals("x", reloaded.getExpression());
        assertTrue(reloaded.getInputSchema().isEmpty());
    }
}
