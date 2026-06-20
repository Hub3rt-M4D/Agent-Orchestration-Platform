package com.flabs.workflow_service.node.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.enums.CodingLaguageEnum;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.persistence.entity.NodeEntity;
import com.flabs.workflow_service.node.persistence.repository.NodeRepository;
import com.flabs.workflow_service.node.web.CreateNodeRequest;
import com.flabs.workflow_service.workflow.persistence.entity.WorkflowEntity;
import com.flabs.workflow_service.workflow.persistence.repository.WorkflowRepository;

@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
class NodeDatabaseIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private NodeService nodeService;

    @Autowired
    private NodeRepository nodeRepository;

    @Autowired
    private WorkflowRepository workflowRepository;

    private UUID createdNodeId;
    private UUID createdWorkflowId;

    @AfterEach
    void tearDown() {
        if (createdNodeId != null) {
            nodeService.deleteNode(createdNodeId);
            createdNodeId = null;
        }

        if (createdWorkflowId != null) {
            workflowRepository.deleteById(createdWorkflowId);
            createdWorkflowId = null;
        }
    }

    @Test
    void createNode_persistsNodeAndWorkflowRelationInPostgres() {
        WorkflowEntity workflow = new WorkflowEntity();
        workflow.setNombre("workflow-db-test");
        workflow.setVersion(1);
        workflow = workflowRepository.save(workflow);
        createdWorkflowId = workflow.getId();

        CreateNodeRequest request = new CreateNodeRequest(
                NodeType.CODE_NODE,
                "code-node-db-test",
                100,
                200,
                "node creado desde test de integracion",
                true,
                30,
                0,
                0,
                workflow.getId(),
                Map.of(
                        "language", CodingLaguageEnum.JAVA.getValue(),
                        "content", "System.out.println(\"db test\");"));

        Node created = nodeService.createNode(request);
        createdNodeId = created.getId();

        assertNotNull(created.getId());

        NodeEntity persisted = nodeRepository.findById(created.getId())
                .orElseThrow(() -> new AssertionError("Node was not persisted"));

        assertEquals(NodeType.CODE_NODE, persisted.getType());
        assertEquals("code-node-db-test", persisted.getName());
        assertNotNull(persisted.getWorkflow());
        assertEquals(workflow.getId(), persisted.getWorkflow().getId());
        assertTrue(nodeRepository.findById(created.getId()).isPresent());
    }
}
