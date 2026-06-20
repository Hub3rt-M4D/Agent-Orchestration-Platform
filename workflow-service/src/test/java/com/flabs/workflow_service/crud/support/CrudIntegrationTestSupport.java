package com.flabs.workflow_service.crud.support;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.annotation.DirtiesContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.domain.enums.TriggerType;
import com.flabs.workflow_service.node.persistence.entity.NodeEntity;
import com.flabs.workflow_service.node.persistence.repository.NodeRepository;
import com.flabs.workflow_service.node.service.NodeService;
import com.flabs.workflow_service.node.web.CreateNodeRequest;
import com.flabs.workflow_service.workflow.domain.Workflow;
import com.flabs.workflow_service.workflow.domain.enums.WorkflowStatus;
import com.flabs.workflow_service.workflow.persistence.repository.WorkflowRepository;
import com.flabs.workflow_service.workflow.service.WorkflowService;
import com.flabs.workflow_service.workflow.web.CreateWorkflowRequest;

@Testcontainers
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
public abstract class CrudIntegrationTestSupport {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    protected NodeService nodeService;

    @Autowired
    protected WorkflowService workflowService;

    @Autowired
    protected NodeRepository nodeRepository;

    @Autowired
    protected WorkflowRepository workflowRepository;

    @AfterEach
    void cleanDatabase() {
        List<UUID> nodeIds = nodeRepository.findAll().stream()
                .map(NodeEntity::getId)
                .toList();

        nodeIds.forEach(nodeService::deleteNode);
        workflowRepository.deleteAll();
    }

    protected Workflow createWorkflow(String prefix) {
        return workflowService.createWorkflow(workflowRequest(unique(prefix)));
    }

    protected Workflow reloadWorkflow(UUID workflowId) {
        return workflowService.findById(workflowId);
    }

    protected CreateWorkflowRequest workflowRequest(String name) {
        return workflowRequest(
                name,
                "workflow description for " + name,
                1,
                WorkflowStatus.DRAFT,
                TriggerType.WEBHOOK,
                null,
                "secret-123",
                Map.of("start", List.of("end")));
    }

    protected CreateWorkflowRequest workflowRequest(
            String name,
            String description,
            int version,
            WorkflowStatus status,
            TriggerType triggerType,
            String cronExpression,
            String webhookSecret,
            Map<String, Object> adjacencyMatrix) {
        CreateWorkflowRequest request = new CreateWorkflowRequest();
        request.setProyectoId(UUID.randomUUID());
        request.setAgenteId(UUID.randomUUID());
        request.setCreadoPor(UUID.randomUUID());
        request.setNombre(name);
        request.setDescripcion(description);
        request.setVersion(version);
        request.setEstado(status);
        request.setTriggerType(triggerType);
        request.setCronExpression(cronExpression);
        request.setWebhookSecret(webhookSecret);
        request.setAdjacencyMatrix(adjacencyMatrix);
        return request;
    }

    protected CreateNodeRequest nodeRequest(
            NodeType type,
            UUID workflowId,
            String name,
            Map<String, Object> config) {
        return nodeRequest(type, workflowId, name, 10, 20, "node description for " + name, true, 30, 1, 5, config);
    }

    protected CreateNodeRequest nodeRequest(
            NodeType type,
            UUID workflowId,
            String name,
            int positionX,
            int positionY,
            String description,
            boolean enabled,
            int timeout,
            int maxRetries,
            int retryDelay,
            Map<String, Object> config) {
        return new CreateNodeRequest(
                type,
                name,
                positionX,
                positionY,
                description,
                enabled,
                timeout,
                maxRetries,
                retryDelay,
                workflowId,
                config);
    }

    protected <T extends Node> T reloadNode(UUID nodeId, Class<T> expectedType) {
        return expectedType.cast(assertInstanceOf(expectedType, nodeService.findById(nodeId)));
    }

    protected boolean containsNode(UUID nodeId, List<Node> nodes) {
        return nodes.stream().anyMatch(node -> nodeId.equals(node.getId()));
    }

    protected boolean containsWorkflow(UUID workflowId, List<Workflow> workflows) {
        return workflows.stream().anyMatch(workflow -> workflowId.equals(workflow.getId()));
    }

    protected String unique(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }
}
