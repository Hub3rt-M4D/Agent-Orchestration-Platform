package com.flabs.workflow_service.node.persistence.handler;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.domain.model.RagNode;
import com.flabs.workflow_service.node.persistence.entity.NodeEntity;
import com.flabs.workflow_service.node.persistence.entity.specialization.RagNodeEntity;
import com.flabs.workflow_service.node.persistence.mapper.RagNodeMapper;
import com.flabs.workflow_service.node.persistence.repository.RagNodeRepository;
import com.flabs.workflow_service.node.exceptions.NodeNotFoundException;

@Component
public class RagNodePersistenceHandler implements NodePersistenceHandler {

    private final RagNodeRepository repository;
    private final RagNodeMapper mapper;

    public RagNodePersistenceHandler(RagNodeRepository repository, RagNodeMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public NodeType getType() {
        return NodeType.RAG_NODE;
    }

    @Override
    public void save(Node domain, NodeEntity nodeEntity) {
        repository.save(mapper.toEntity((RagNode) domain, nodeEntity));
    }

    @Override
    public Node load(NodeEntity nodeEntity) {
        RagNodeEntity entity = repository.findById(nodeEntity.getId())
                .orElseThrow(() -> new NodeNotFoundException("RAG node", nodeEntity.getId()));
        return mapper.toDomain(nodeEntity, entity);
    }

    @Override
    public void update(Node domain, NodeEntity nodeEntity) {
        RagNodeEntity entity = repository.findById(nodeEntity.getId())
                .orElseThrow(() -> new NodeNotFoundException("RAG node", nodeEntity.getId()));
        mapper.updateEntity(entity, (RagNode) domain);
        repository.save(entity);
    }

    @Override
    public void delete(UUID id) {
        repository.deleteById(id);
    }
}
