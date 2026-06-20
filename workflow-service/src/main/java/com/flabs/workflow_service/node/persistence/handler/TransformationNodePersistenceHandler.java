package com.flabs.workflow_service.node.persistence.handler;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.domain.model.TransformationNode;
import com.flabs.workflow_service.node.persistence.entity.NodeEntity;
import com.flabs.workflow_service.node.persistence.entity.specialization.TransformationNodeEntity;
import com.flabs.workflow_service.node.persistence.mapper.TransformationNodeMapper;
import com.flabs.workflow_service.node.persistence.repository.TransformationNodeRepository;
import com.flabs.workflow_service.node.exceptions.NodeNotFoundException;

@Component
public class TransformationNodePersistenceHandler implements NodePersistenceHandler {

    private final TransformationNodeRepository repository;
    private final TransformationNodeMapper mapper;

    public TransformationNodePersistenceHandler(TransformationNodeRepository repository, TransformationNodeMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public NodeType getType() {
        return NodeType.TRANSFORMATION_NODE;
    }

    @Override
    public void save(Node domain, NodeEntity nodeEntity) {
        repository.save(mapper.toEntity((TransformationNode) domain, nodeEntity));
    }

    @Override
    public Node load(NodeEntity nodeEntity) {
        TransformationNodeEntity entity = repository.findById(nodeEntity.getId())
                .orElseThrow(() -> new NodeNotFoundException("Transformation node", nodeEntity.getId()));
        return mapper.toDomain(nodeEntity, entity);
    }

    @Override
    public void update(Node domain, NodeEntity nodeEntity) {
        TransformationNodeEntity entity = repository.findById(nodeEntity.getId())
                .orElseThrow(() -> new NodeNotFoundException("Transformation node", nodeEntity.getId()));
        mapper.updateEntity(entity, (TransformationNode) domain);
        repository.save(entity);
    }

    @Override
    public void delete(UUID id) {
        repository.deleteById(id);
    }
}
