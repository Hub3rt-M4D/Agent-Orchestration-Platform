package com.flabs.workflow_service.node.persistence.handler;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.flabs.workflow_service.node.domain.Node;
import com.flabs.workflow_service.node.domain.enums.NodeType;
import com.flabs.workflow_service.node.domain.model.CodeNode;
import com.flabs.workflow_service.node.persistence.entity.NodeEntity;
import com.flabs.workflow_service.node.persistence.entity.specialization.CodeNodeEntity;
import com.flabs.workflow_service.node.persistence.mapper.CodeNodeMapper;
import com.flabs.workflow_service.node.persistence.repository.CodeNodeRepository;
import com.flabs.workflow_service.node.exceptions.NodeNotFoundException;

@Component
public class CodeNodePersistenceHandler implements NodePersistenceHandler {

    private final CodeNodeRepository repository;
    private final CodeNodeMapper mapper;

    public CodeNodePersistenceHandler(CodeNodeRepository repository, CodeNodeMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public NodeType getType() {
        return NodeType.CODE_NODE;
    }

    @Override
    public void save(Node domain, NodeEntity nodeEntity) {
        repository.save(mapper.toEntity((CodeNode) domain, nodeEntity));
    }

    @Override
    public Node load(NodeEntity nodeEntity) {
        CodeNodeEntity entity = repository.findById(nodeEntity.getId())
                .orElseThrow(() -> new NodeNotFoundException("Code node", nodeEntity.getId()));
        return mapper.toDomain(nodeEntity, entity);
    }

    @Override
    public void update(Node domain, NodeEntity nodeEntity) {
        CodeNodeEntity entity = repository.findById(nodeEntity.getId())
                .orElseThrow(() -> new NodeNotFoundException("Code node", nodeEntity.getId()));
        mapper.updateEntity(entity, (CodeNode) domain);
        repository.save(entity);
    }

    @Override
    public void delete(UUID id) {
        repository.deleteById(id);
    }
}
