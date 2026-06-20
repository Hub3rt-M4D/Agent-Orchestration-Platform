package com.flabs.workflow_service.node.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.flabs.workflow_service.firewall.AiFirewallGuardService;
import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.creator.NodeCreator;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.persistence.entity.NodeEntity;
import com.flabs.workflow_service.node.persistence.handler.NodePersistenceHandler;
import com.flabs.workflow_service.node.persistence.mapper.NodeEntityMapper;
import com.flabs.workflow_service.node.persistence.repository.NodeRepository;
import com.flabs.workflow_service.node.web.CreateNodeRequest;
import com.flabs.workflow_service.workflow.persistence.entity.WorkflowEntity;
import com.flabs.workflow_service.workflow.persistence.repository.WorkflowRepository;
import com.flabs.workflow_service.node.exceptions.InvalidNodeTypeException;
import com.flabs.workflow_service.node.exceptions.NodeNotFoundException;
import com.flabs.workflow_service.workflow.exceptions.WorkflowNotFoundException;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;

@Service
public class NodeService {

    private static final Logger log = LoggerFactory.getLogger(NodeService.class);

    private final NodeRepository nodeRepository;
    private final NodeEntityMapper mapper;
    private final Map<NodeType, NodeCreator> creators;
    private final Map<NodeType, NodePersistenceHandler> handlers;
    private final Validator validator;
    private final WorkflowRepository workflowRepository;
    private final AiFirewallGuardService aiFirewallGuardService;

    public NodeService(
            NodeRepository nodeRepository,
            NodeEntityMapper mapper,
            List<NodeCreator> creators,
            List<NodePersistenceHandler> handlers,
            Validator validator,
            WorkflowRepository workflowRepository,
            AiFirewallGuardService aiFirewallGuardService) {
        this.nodeRepository = nodeRepository;
        this.mapper = mapper;
        this.creators = creators.stream().collect(Collectors.toMap(NodeCreator::getType, Function.identity()));
        this.handlers = handlers.stream().collect(Collectors.toMap(NodePersistenceHandler::getType, Function.identity()));
        this.validator = validator;
        this.workflowRepository = workflowRepository;
        this.aiFirewallGuardService = aiFirewallGuardService;
    }

    @Transactional
    public Node createNode(CreateNodeRequest request) {
        aiFirewallGuardService.validateNodeSave(request);
        NodeCreator creator = getNodeCreatorByType(request);
        Node domain = creator.create(request);
        validate(domain);
        NodeEntity nodeEntity = toNodeEntityAndSave(domain, request);
        handlers.get(domain.getType()).save(domain, nodeEntity);
        domain.setId(nodeEntity.getId());
        log.info("Nodo creado id={} type={} workflowId={} name='{}'",
                domain.getId(), domain.getType(), request.getWorkflowId(), domain.getName());
        return domain;
    }

    private NodeCreator getNodeCreatorByType(CreateNodeRequest request) {
        NodeCreator creator = creators.get(request.getType());
        if (creator == null) {
            log.warn("Tipo de nodo no soportado type='{}'", request.getType());
            throw new InvalidNodeTypeException("Unsupported node type: " + request.getType());
        }
        return creator;
    }

    private NodeEntity toNodeEntityAndSave(Node domain, CreateNodeRequest request) {
        NodeEntity nodeEntity = mapper.toNodeEntity(domain);
        nodeEntity.setWorkflow(resolveWorkflow(request.getWorkflowId()));
        nodeEntity = nodeRepository.save(nodeEntity);
        return nodeEntity;
    }

    @Transactional(readOnly = true)
    public Node findById(UUID id) {
        NodeEntity nodeEntity = nodeRepository.findById(id)
                .orElseThrow(() -> new NodeNotFoundException("Node", id));
        return handlers.get(nodeEntity.getType()).load(nodeEntity);
    }

    @Transactional(readOnly = true)
    public List<Node> findAll() {
        return nodeRepository.findAll().stream()
                .map(entity -> handlers.get(entity.getType()).load(entity))
                .toList();
    }

    @Transactional
    public Node updateNode(UUID id, CreateNodeRequest request) {
        aiFirewallGuardService.validateNodeSave(request);
        NodeCreator creator = getNodeCreatorByType(request);
        Node domain = creator.create(request);
        validate(domain);

        NodeEntity nodeEntity = nodeRepository.findById(id)
                .orElseThrow(() -> new NodeNotFoundException("Node", id));

        mapper.updateNodeEntity(nodeEntity, domain);
        nodeEntity.setWorkflow(resolveWorkflow(request.getWorkflowId()));
        nodeRepository.save(nodeEntity);
        handlers.get(domain.getType()).update(domain, nodeEntity);

        domain.setId(id);
        log.info("Nodo actualizado id={} type={}", id, domain.getType());
        return domain;
    }

    @Transactional
    public Node updateNode(UUID id, Node updated) {
        validate(updated);

        NodeEntity nodeEntity = nodeRepository.findById(id)
                .orElseThrow(() -> new NodeNotFoundException("Node", id));

        mapper.updateNodeEntity(nodeEntity, updated);
        nodeRepository.save(nodeEntity);
        handlers.get(updated.getType()).update(updated, nodeEntity);

        updated.setId(id);
        return updated;
    }

    @Transactional
    public void deleteNode(UUID id) {
        NodeEntity nodeEntity = nodeRepository.findById(id)
                .orElseThrow(() -> new NodeNotFoundException("Node", id));
        handlers.get(nodeEntity.getType()).delete(id);
        nodeRepository.deleteById(id);
        log.info("Nodo eliminado id={} type={}", id, nodeEntity.getType());
    }

    private void validate(Node node) {
        var violations = validator.validate(node);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException("Node validation failed", violations);
        }
    }

    private WorkflowEntity resolveWorkflow(UUID workflowId) {
        if (workflowId == null) {
            return null;
        }

        return workflowRepository.findById(workflowId)
                .orElseThrow(() -> new WorkflowNotFoundException("Workflow", workflowId));
    }

    @Transactional(readOnly = true)
    public List<Node> getNodesByWorkflowId(UUID workflowId) {
        List<NodeEntity> nodes = nodeRepository.findByWorkflowId(workflowId);
        if (nodes.isEmpty()) {
            throw new NodeNotFoundException("Nodes for workflow", workflowId);
        }
        List<Node> result = nodes.stream()
                .map(entity -> handlers.get(entity.getType()).load(entity))
                .toList();
        log.debug("Nodos cargados para workflow workflowId={} count={}", workflowId, result.size());
        return result;
    }
}
