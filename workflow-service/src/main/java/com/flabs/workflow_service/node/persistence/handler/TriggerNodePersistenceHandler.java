package com.flabs.workflow_service.node.persistence.handler;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.domain.model.TriggerNode;
import com.flabs.workflow_service.node.persistence.entity.NodeEntity;
import com.flabs.workflow_service.node.persistence.entity.specialization.TriggerNodeEntity;
import com.flabs.workflow_service.node.persistence.mapper.TriggerNodeMapper;
import com.flabs.workflow_service.node.persistence.repository.TriggerNodeRepository;
import com.flabs.workflow_service.node.exceptions.NodeNotFoundException;

@Component
public class TriggerNodePersistenceHandler implements NodePersistenceHandler {

    private final TriggerNodeRepository repository;
    private final TriggerNodeMapper mapper;

    public TriggerNodePersistenceHandler(TriggerNodeRepository repository, TriggerNodeMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public NodeType getType() {
        return NodeType.TRIGGER_NODE;
    }

    @Override
    public void save(Node domain, NodeEntity nodeEntity) {
        repository.save(mapper.toEntity((TriggerNode) domain, nodeEntity));
    }

    @Override
    public Node load(NodeEntity nodeEntity) {
        TriggerNodeEntity entity = repository.findById(nodeEntity.getId())
                .orElseThrow(() -> new NodeNotFoundException("Trigger node", nodeEntity.getId()));
        return mapper.toDomain(nodeEntity, entity);
    }

    @Override
    public void update(Node domain, NodeEntity nodeEntity) {
        TriggerNodeEntity entity = repository.findById(nodeEntity.getId())
                .orElseThrow(() -> new NodeNotFoundException("Trigger node", nodeEntity.getId()));
        mapper.updateEntity(entity, (TriggerNode) domain);
        repository.save(entity);
    }

    @Override
    public void delete(UUID id) {
        repository.deleteById(id);
    }
}
