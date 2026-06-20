package com.flabs.workflow_service.node.persistence.handler;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.domain.model.HumanInTheLoopNode;
import com.flabs.workflow_service.node.persistence.entity.NodeEntity;
import com.flabs.workflow_service.node.persistence.entity.specialization.HumanInTheLoopNodeEntity;
import com.flabs.workflow_service.node.persistence.mapper.HumanInTheLoopNodeMapper;
import com.flabs.workflow_service.node.persistence.repository.HumanInTheLoopNodeRepository;
import com.flabs.workflow_service.node.exceptions.NodeNotFoundException;

@Component
public class HumanInTheLoopNodePersistenceHandler implements NodePersistenceHandler {

    private final HumanInTheLoopNodeRepository repository;
    private final HumanInTheLoopNodeMapper mapper;

    public HumanInTheLoopNodePersistenceHandler(HumanInTheLoopNodeRepository repository, HumanInTheLoopNodeMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public NodeType getType() {
        return NodeType.HUMAN_IN_THE_LOOP_NODE;
    }

    @Override
    public void save(Node domain, NodeEntity nodeEntity) {
        repository.save(mapper.toEntity((HumanInTheLoopNode) domain, nodeEntity));
    }

    @Override
    public Node load(NodeEntity nodeEntity) {
        HumanInTheLoopNodeEntity entity = repository.findById(nodeEntity.getId())
                .orElseThrow(() -> new NodeNotFoundException("Human-in-the-loop node", nodeEntity.getId()));
        return mapper.toDomain(nodeEntity, entity);
    }

    @Override
    public void update(Node domain, NodeEntity nodeEntity) {
        HumanInTheLoopNodeEntity entity = repository.findById(nodeEntity.getId())
                .orElseThrow(() -> new NodeNotFoundException("Human-in-the-loop node", nodeEntity.getId()));
        mapper.updateEntity(entity, (HumanInTheLoopNode) domain);
        repository.save(entity);
    }

    @Override
    public void delete(UUID id) {
        repository.deleteById(id);
    }
}
