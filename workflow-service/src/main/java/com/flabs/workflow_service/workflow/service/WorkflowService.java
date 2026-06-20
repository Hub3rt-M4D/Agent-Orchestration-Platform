package com.flabs.workflow_service.workflow.service;

import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.flabs.workflow_service.firewall.AiFirewallGuardService;
import com.flabs.workflow_service.node.persistence.repository.NodeRepository;
import com.flabs.workflow_service.node.service.NodeService;
import com.flabs.workflow_service.workflow.domain.Workflow;
import com.flabs.workflow_service.workflow.persistence.entity.WorkflowEntity;
import com.flabs.workflow_service.workflow.persistence.mapper.WorkflowEntityMapper;
import com.flabs.workflow_service.workflow.persistence.repository.WorkflowRepository;
import com.flabs.workflow_service.workflow.web.CreateWorkflowRequest;

import com.flabs.workflow_service.workflow.exceptions.WorkflowNotFoundException;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;

@Service
public class WorkflowService {

    private static final Logger log = LoggerFactory.getLogger(WorkflowService.class);

    private final WorkflowRepository workflowRepository;
    private final WorkflowEntityMapper mapper;
    private final Validator validator;
    private final NodeRepository nodeRepository;
    private final NodeService nodeService;
    private final AiFirewallGuardService aiFirewallGuardService;

    public WorkflowService(
            WorkflowRepository workflowRepository,
            WorkflowEntityMapper mapper,
            Validator validator,
            NodeRepository nodeRepository,
            NodeService nodeService,
            AiFirewallGuardService aiFirewallGuardService) {
        this.workflowRepository = workflowRepository;
        this.mapper = mapper;
        this.validator = validator;
        this.nodeRepository = nodeRepository;
        this.nodeService = nodeService;
        this.aiFirewallGuardService = aiFirewallGuardService;
    }

    @Transactional
    public Workflow createWorkflow(CreateWorkflowRequest request) {
        aiFirewallGuardService.validateWorkflowSave(request);
        Workflow domain = toDomain(request);
        validate(domain);
        WorkflowEntity entity = mapper.toEntity(domain);
        entity = workflowRepository.save(entity);
        log.info("Workflow creado id={} nombre='{}' trigger={}", entity.getId(), entity.getNombre(), entity.getTriggerType());
        return mapper.toDomain(entity);
    }

    @Transactional(readOnly = true)
    public Workflow findById(UUID id) {
        WorkflowEntity entity = workflowRepository.findById(id)
                .orElseThrow(() -> new WorkflowNotFoundException("Workflow", id));
        return mapper.toDomain(entity);
    }

    @Transactional(readOnly = true)
    public List<Workflow> findAll() {
        List<Workflow> result = workflowRepository.findAll().stream()
                .map(mapper::toDomain)
                .toList();
        log.debug("Listando workflows count={}", result.size());
        return result;
    }

    @Transactional
    public Workflow updateWorkflow(UUID id, CreateWorkflowRequest request) {
        WorkflowEntity entity = workflowRepository.findById(id)
                .orElseThrow(() -> new WorkflowNotFoundException("Workflow", id));
        aiFirewallGuardService.validateWorkflowSave(request);
        Workflow updated = toDomain(request);
        validate(updated);
        mapper.updateEntity(entity, updated);
        entity = workflowRepository.save(entity);
        log.info("Workflow actualizado id={} nombre='{}' version={}", id, entity.getNombre(), entity.getVersion());
        return mapper.toDomain(entity);
    }

    @Transactional
    public void deleteWorkflow(UUID id) {
        workflowRepository.findById(id)
                .orElseThrow(() -> new WorkflowNotFoundException("Workflow", id));
        List<com.flabs.workflow_service.node.persistence.entity.NodeEntity> nodes = nodeRepository.findByWorkflowId(id);
        log.debug("Eliminando nodos de workflow id={} nodeCount={}", id, nodes.size());
        nodes.forEach(node -> nodeService.deleteNode(node.getId()));
        workflowRepository.deleteById(id);
        log.info("Workflow eliminado id={} nodesRemoved={}", id, nodes.size());
    }

    private Workflow toDomain(CreateWorkflowRequest request) {
        Workflow workflow = new Workflow();
        workflow.setProyectoId(request.getProyectoId());
        workflow.setAgenteId(request.getAgenteId());
        workflow.setCreadoPor(request.getCreadoPor());
        workflow.setNombre(request.getNombre());
        workflow.setDescripcion(request.getDescripcion());
        workflow.setVersion(request.getVersion());
        workflow.setEstado(request.getEstado());
        workflow.setTriggerType(request.getTriggerType());
        workflow.setCronExpression(request.getCronExpression());
        workflow.setWebhookSecret(request.getWebhookSecret());
        workflow.setAdjacencyMatrix(request.getAdjacencyMatrix());
        return workflow;
    }

    private void validate(Workflow workflow) {
        var violations = validator.validate(workflow);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException("Workflow validation failed", violations);
        }
    }
}
