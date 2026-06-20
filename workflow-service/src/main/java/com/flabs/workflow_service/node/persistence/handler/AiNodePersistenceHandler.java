package com.flabs.workflow_service.node.persistence.handler;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.domain.model.AiNode;
import com.flabs.workflow_service.node.persistence.entity.NodeEntity;
import com.flabs.workflow_service.node.persistence.entity.specialization.AiNodeEntity;
import com.flabs.workflow_service.node.persistence.mapper.AiNodeMapper;
import com.flabs.workflow_service.node.persistence.repository.AiNodeRepository;
import com.flabs.workflow_service.node.exceptions.NodeNotFoundException;

@Component
public class AiNodePersistenceHandler implements NodePersistenceHandler {

    private final AiNodeRepository repository;
    private final AiNodeMapper mapper;

    public AiNodePersistenceHandler(AiNodeRepository repository, AiNodeMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public NodeType getType() {
        return NodeType.AI_NODE;
    }

    @Override
    public void save(Node domain, NodeEntity nodeEntity) {
        repository.save(mapper.toEntity((AiNode) domain, nodeEntity));
    }

    @Override
    public Node load(NodeEntity nodeEntity) {
        AiNodeEntity entity = repository.findById(nodeEntity.getId())
                .orElseThrow(() -> new NodeNotFoundException("AI node", nodeEntity.getId()));
        return mapper.toDomain(nodeEntity, entity);
    }

    @Override
    public void update(Node domain, NodeEntity nodeEntity) {
        AiNodeEntity entity = repository.findById(nodeEntity.getId())
                .orElseThrow(() -> new NodeNotFoundException("AI node", nodeEntity.getId()));
        mapper.updateEntity(entity, (AiNode) domain);
        repository.save(entity);
    }

    @Override
    public void delete(UUID id) {
        repository.deleteById(id);
    }
}
