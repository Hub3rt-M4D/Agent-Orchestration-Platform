package com.flabs.workflow_service.node.persistence.handler;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.domain.model.InternalToolNode;
import com.flabs.workflow_service.node.persistence.entity.NodeEntity;
import com.flabs.workflow_service.node.persistence.entity.specialization.InternalToolNodeEntity;
import com.flabs.workflow_service.node.persistence.mapper.InternalToolNodeMapper;
import com.flabs.workflow_service.node.persistence.repository.InternalToolNodeRepository;
import com.flabs.workflow_service.node.exceptions.NodeNotFoundException;

@Component
public class InternalToolNodePersistenceHandler implements NodePersistenceHandler {

    private final InternalToolNodeRepository repository;
    private final InternalToolNodeMapper mapper;

    public InternalToolNodePersistenceHandler(
            InternalToolNodeRepository repository, InternalToolNodeMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public NodeType getType() {
        return NodeType.INTERNAL_TOOL_NODE;
    }

    @Override
    public void save(Node domain, NodeEntity nodeEntity) {
        repository.save(mapper.toEntity((InternalToolNode) domain, nodeEntity));
    }

    @Override
    public Node load(NodeEntity nodeEntity) {
        InternalToolNodeEntity entity = repository.findById(nodeEntity.getId())
                .orElseThrow(() -> new NodeNotFoundException("Internal tool node", nodeEntity.getId()));
        return mapper.toDomain(nodeEntity, entity);
    }

    @Override
    public void update(Node domain, NodeEntity nodeEntity) {
        InternalToolNodeEntity entity = repository.findById(nodeEntity.getId())
                .orElseThrow(() -> new NodeNotFoundException("Internal tool node", nodeEntity.getId()));
        mapper.updateEntity(entity, (InternalToolNode) domain);
        repository.save(entity);
    }

    @Override
    public void delete(UUID id) {
        repository.deleteById(id);
    }
}
