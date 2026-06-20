package com.flabs.workflow_service.node.persistence.handler;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.domain.model.ToolNode;
import com.flabs.workflow_service.node.persistence.entity.NodeEntity;
import com.flabs.workflow_service.node.persistence.entity.specialization.ToolNodeEntity;
import com.flabs.workflow_service.node.persistence.mapper.ToolNodeMapper;
import com.flabs.workflow_service.node.persistence.repository.ToolNodeRepository;
import com.flabs.workflow_service.node.exceptions.NodeNotFoundException;

@Component
public class ToolNodePersistenceHandler implements NodePersistenceHandler {

    private final ToolNodeRepository repository;
    private final ToolNodeMapper mapper;

    public ToolNodePersistenceHandler(ToolNodeRepository repository, ToolNodeMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public NodeType getType() {
        return NodeType.TOOL_NODE;
    }

    @Override
    public void save(Node domain, NodeEntity nodeEntity) {
        repository.save(mapper.toEntity((ToolNode) domain, nodeEntity));
    }

    @Override
    public Node load(NodeEntity nodeEntity) {
        ToolNodeEntity entity = repository.findById(nodeEntity.getId())
                .orElseThrow(() -> new NodeNotFoundException("Tool node", nodeEntity.getId()));
        return mapper.toDomain(nodeEntity, entity);
    }

    @Override
    public void update(Node domain, NodeEntity nodeEntity) {
        ToolNodeEntity entity = repository.findById(nodeEntity.getId())
                .orElseThrow(() -> new NodeNotFoundException("Tool node", nodeEntity.getId()));
        mapper.updateEntity(entity, (ToolNode) domain);
        repository.save(entity);
    }

    @Override
    public void delete(UUID id) {
        repository.deleteById(id);
    }
}
