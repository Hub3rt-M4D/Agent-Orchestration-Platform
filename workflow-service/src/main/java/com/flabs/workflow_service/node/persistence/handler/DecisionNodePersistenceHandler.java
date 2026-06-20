package com.flabs.workflow_service.node.persistence.handler;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.domain.model.DecisionNode;
import com.flabs.workflow_service.node.persistence.entity.NodeEntity;
import com.flabs.workflow_service.node.persistence.entity.specialization.DecisionNodeEntity;
import com.flabs.workflow_service.node.persistence.mapper.DecisionNodeMapper;
import com.flabs.workflow_service.node.persistence.repository.DecisionNodeRepository;
import com.flabs.workflow_service.node.exceptions.NodeNotFoundException;

@Component
public class DecisionNodePersistenceHandler implements NodePersistenceHandler {

    private final DecisionNodeRepository repository;
    private final DecisionNodeMapper mapper;

    public DecisionNodePersistenceHandler(DecisionNodeRepository repository, DecisionNodeMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public NodeType getType() {
        return NodeType.DECISION_NODE;
    }

    @Override
    public void save(Node domain, NodeEntity nodeEntity) {
        repository.save(mapper.toEntity((DecisionNode) domain, nodeEntity));
    }

    @Override
    public Node load(NodeEntity nodeEntity) {
        DecisionNodeEntity entity = repository.findById(nodeEntity.getId())
                .orElseThrow(() -> new NodeNotFoundException("Decision node", nodeEntity.getId()));
        return mapper.toDomain(nodeEntity, entity);
    }

    @Override
    public void update(Node domain, NodeEntity nodeEntity) {
        DecisionNodeEntity entity = repository.findById(nodeEntity.getId())
                .orElseThrow(() -> new NodeNotFoundException("Decision node", nodeEntity.getId()));
        mapper.updateEntity(entity, (DecisionNode) domain);
        repository.save(entity);
    }

    @Override
    public void delete(UUID id) {
        repository.deleteById(id);
    }
}
