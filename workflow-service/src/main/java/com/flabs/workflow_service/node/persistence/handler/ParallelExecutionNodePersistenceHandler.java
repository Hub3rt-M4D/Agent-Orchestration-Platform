package com.flabs.workflow_service.node.persistence.handler;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.domain.model.ParallelExecutionNode;
import com.flabs.workflow_service.node.exceptions.NodeNotFoundException;
import com.flabs.workflow_service.node.persistence.entity.NodeEntity;
import com.flabs.workflow_service.node.persistence.entity.specialization.ParallelExecutionNodeEntity;
import com.flabs.workflow_service.node.persistence.mapper.ParallelExecutionNodeMapper;
import com.flabs.workflow_service.node.persistence.repository.ParallelExecutionNodeRepository;

@Component
public class ParallelExecutionNodePersistenceHandler implements NodePersistenceHandler {

    private final ParallelExecutionNodeRepository repository;
    private final ParallelExecutionNodeMapper mapper;

    public ParallelExecutionNodePersistenceHandler(
            ParallelExecutionNodeRepository repository,
            ParallelExecutionNodeMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public NodeType getType() {
        return NodeType.PARALLEL_EXECUTION_NODE;
    }

    @Override
    public void save(Node domain, NodeEntity nodeEntity) {
        repository.save(mapper.toEntity((ParallelExecutionNode) domain, nodeEntity));
    }

    @Override
    public Node load(NodeEntity nodeEntity) {
        ParallelExecutionNodeEntity entity = repository.findById(nodeEntity.getId())
                .orElseThrow(() -> new NodeNotFoundException("Parallel execution node", nodeEntity.getId()));
        return mapper.toDomain(nodeEntity, entity);
    }

    @Override
    public void update(Node domain, NodeEntity nodeEntity) {
        ParallelExecutionNodeEntity entity = repository.findById(nodeEntity.getId())
                .orElseThrow(() -> new NodeNotFoundException("Parallel execution node", nodeEntity.getId()));
        mapper.updateEntity(entity, (ParallelExecutionNode) domain);
        repository.save(entity);
    }

    @Override
    public void delete(UUID id) {
        repository.deleteById(id);
    }
}
