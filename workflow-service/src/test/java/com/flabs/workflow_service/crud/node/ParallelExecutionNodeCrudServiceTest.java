package com.flabs.workflow_service.crud.node;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.flabs.workflow_service.crud.support.CrudIntegrationTestSupport;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.domain.model.ParallelExecutionNode;
import com.flabs.workflow_service.node.exceptions.NodeNotFoundException;

import jakarta.validation.ConstraintViolationException;

@SpringBootTest
class ParallelExecutionNodeCrudServiceTest extends CrudIntegrationTestSupport {

    @Test
    void createFindUpdateDeleteParallelExecutionNode_happyPath() {
        var workflow = createWorkflow("parallel-execution-workflow");
        var createRequest = nodeRequest(
                NodeType.PARALLEL_EXECUTION_NODE,
                workflow.getId(),
                unique("parallel-execution-node"),
                Map.of(
                        "executionNodes",
                        List.of(UUID.randomUUID().toString(), UUID.randomUUID().toString())));

        ParallelExecutionNode created = (ParallelExecutionNode) nodeService.createNode(createRequest);

        assertNotNull(created.getId());
        assertTrue(containsNode(created.getId(), nodeService.findAll()));
        assertTrue(containsNode(created.getId(), nodeService.getNodesByWorkflowId(workflow.getId())));

        ParallelExecutionNode found = reloadNode(created.getId(), ParallelExecutionNode.class);
        assertEquals(2, found.getExecutionNodes().size());

        var updateRequest = nodeRequest(
                NodeType.PARALLEL_EXECUTION_NODE,
                workflow.getId(),
                unique("parallel-execution-node-updated"),
                Map.of(
                        "executionNodes",
                        List.of(UUID.randomUUID())));

        ParallelExecutionNode updated = (ParallelExecutionNode) nodeService.updateNode(created.getId(), updateRequest);

        assertEquals(created.getId(), updated.getId());
        assertEquals(1, reloadNode(created.getId(), ParallelExecutionNode.class).getExecutionNodes().size());

        nodeService.deleteNode(created.getId());

        assertThrows(NodeNotFoundException.class, () -> nodeService.findById(created.getId()));
    }

    @Test
    void createParallelExecutionNode_withEmptyExecutionNodes_throwsConstraintViolationException() {
        var workflow = createWorkflow("parallel-execution-invalid-workflow");
        var invalidRequest = nodeRequest(
                NodeType.PARALLEL_EXECUTION_NODE,
                workflow.getId(),
                unique("parallel-execution-node-invalid"),
                Map.of("executionNodes", List.of()));

        assertThrows(ConstraintViolationException.class, () -> nodeService.createNode(invalidRequest));
    }

    @Test
    void createParallelExecutionNode_withSingleExecutionNode_persistsAsEdgeCase() {
        var workflow = createWorkflow("parallel-execution-edge-workflow");
        var edgeRequest = nodeRequest(
                NodeType.PARALLEL_EXECUTION_NODE,
                workflow.getId(),
                unique("parallel-execution-node-edge"),
                Map.of("executionNodes", List.of(UUID.randomUUID())));

        ParallelExecutionNode created = (ParallelExecutionNode) nodeService.createNode(edgeRequest);
        ParallelExecutionNode reloaded = reloadNode(created.getId(), ParallelExecutionNode.class);

        assertEquals(1, reloaded.getExecutionNodes().size());
    }
}
