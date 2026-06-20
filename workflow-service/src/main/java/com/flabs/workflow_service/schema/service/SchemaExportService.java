package com.flabs.workflow_service.schema.service;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.flabs.workflow_service.schema.persistence.entity.NodeSchemaEntity;
import com.flabs.workflow_service.schema.persistence.entity.WorkflowSchemaEntity;
import com.flabs.workflow_service.schema.persistence.repository.NodeSchemaRepository;
import com.flabs.workflow_service.schema.persistence.repository.WorkflowSchemaRepository;
import com.flabs.workflow_service.schema.web.CreateNodeSchemaRequest;
import com.flabs.workflow_service.schema.web.CreateWorkflowSchemaRequest;
import com.flabs.workflow_service.schema.web.NodeSchemaResponse;
import com.flabs.workflow_service.schema.web.WorkflowSchemaResponse;
import com.flabs.workflow_service.workflow.exceptions.WorkflowNotFoundException;
import com.flabs.workflow_service.workflow.persistence.repository.WorkflowRepository;

@Service
public class SchemaExportService {

    private static final String GENERAL_DEPARTMENT = "GENERAL";

    private final NodeSchemaRepository nodeSchemaRepository;
    private final WorkflowSchemaRepository workflowSchemaRepository;
    private final WorkflowRepository workflowRepository;

    public SchemaExportService(
            NodeSchemaRepository nodeSchemaRepository,
            WorkflowSchemaRepository workflowSchemaRepository,
            WorkflowRepository workflowRepository) {
        this.nodeSchemaRepository = nodeSchemaRepository;
        this.workflowSchemaRepository = workflowSchemaRepository;
        this.workflowRepository = workflowRepository;
    }

    @Transactional
    public NodeSchemaResponse createNodeSchema(CreateNodeSchemaRequest request) {
        NodeSchemaEntity entity = new NodeSchemaEntity();
        entity.setDepartment(normalizeDepartment(request.department()));
        entity.setName(request.name().trim());
        entity.setDescription(cleanText(request.description()));
        entity.setFrontendType(request.frontendType().trim());
        entity.setNodeData(request.nodeData() != null ? request.nodeData() : Map.of());
        return toNodeResponse(nodeSchemaRepository.save(entity));
    }

    @Transactional(readOnly = true)
    public List<NodeSchemaResponse> findAllNodeSchemas() {
        return nodeSchemaRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toNodeResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<NodeSchemaResponse> findNodeSchemasForDepartment(String department) {
        String normalized = normalizeDepartment(department);
        return nodeSchemaRepository.findByDepartmentInOrderByCreatedAtDesc(List.of(normalized, GENERAL_DEPARTMENT))
                .stream()
                .map(this::toNodeResponse)
                .toList();
    }

    @Transactional
    public void deleteNodeSchema(UUID id) {
        nodeSchemaRepository.deleteById(id);
    }

    @Transactional
    public WorkflowSchemaResponse createWorkflowSchema(CreateWorkflowSchemaRequest request) {
        if (!workflowRepository.existsById(request.workflowId())) {
            throw new WorkflowNotFoundException("Workflow", request.workflowId());
        }

        WorkflowSchemaEntity entity = new WorkflowSchemaEntity();
        entity.setDepartment(normalizeDepartment(request.department()));
        entity.setName(request.name().trim());
        entity.setDescription(cleanText(request.description()));
        entity.setWorkflowId(request.workflowId());
        return toWorkflowResponse(workflowSchemaRepository.save(entity));
    }

    @Transactional(readOnly = true)
    public List<WorkflowSchemaResponse> findAllWorkflowSchemas() {
        return workflowSchemaRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toWorkflowResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<WorkflowSchemaResponse> findWorkflowSchemasForDepartment(String department) {
        String normalized = normalizeDepartment(department);
        return workflowSchemaRepository.findByDepartmentInOrderByCreatedAtDesc(List.of(normalized, GENERAL_DEPARTMENT))
                .stream()
                .map(this::toWorkflowResponse)
                .toList();
    }

    @Transactional
    public void deleteWorkflowSchema(UUID id) {
        workflowSchemaRepository.deleteById(id);
    }

    private NodeSchemaResponse toNodeResponse(NodeSchemaEntity entity) {
        return new NodeSchemaResponse(
                entity.getId(),
                entity.getDepartment(),
                entity.getName(),
                entity.getDescription(),
                entity.getFrontendType(),
                entity.getNodeData(),
                entity.getCreatedAt());
    }

    private WorkflowSchemaResponse toWorkflowResponse(WorkflowSchemaEntity entity) {
        return new WorkflowSchemaResponse(
                entity.getId(),
                entity.getDepartment(),
                entity.getName(),
                entity.getDescription(),
                entity.getWorkflowId(),
                entity.getCreatedAt());
    }

    private String normalizeDepartment(String department) {
        if (department == null || department.isBlank()) {
            return GENERAL_DEPARTMENT;
        }
        return department.trim().toUpperCase(Locale.ROOT);
    }

    private String cleanText(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
