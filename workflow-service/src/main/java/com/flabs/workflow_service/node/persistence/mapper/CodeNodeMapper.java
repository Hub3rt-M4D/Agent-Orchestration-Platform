package com.flabs.workflow_service.node.persistence.mapper;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.flabs.workflow_service.node.domain.enums.CodingLaguageEnum;
import com.flabs.workflow_service.node.domain.model.CodeNode;
import com.flabs.workflow_service.node.persistence.entity.NodeEntity;
import com.flabs.workflow_service.node.persistence.entity.specialization.CodeNodeEntity;

@Component
public class CodeNodeMapper implements SpecializationMapper<CodeNode, CodeNodeEntity> {

    @Override
    public CodeNodeEntity toEntity(CodeNode domain, NodeEntity nodeEntity) {
        CodeNodeEntity entity = new CodeNodeEntity();
        entity.setNode(nodeEntity);
        applyFields(entity, domain);
        return entity;
    }

    @Override
    public void updateEntity(CodeNodeEntity entity, CodeNode domain) {
        applyFields(entity, domain);
    }

    @Override
    public CodeNode toDomain(NodeEntity nodeEntity, CodeNodeEntity entity) {
        return NodeMapperUtils.withId(
                new CodeNode(
                        NodeMapperUtils.fieldsFrom(nodeEntity),
                        CodingLaguageEnum.from(entity.getLanguage()),
                        entity.getRuntime(),
                        entity.getContent(),
                        toStringMap(entity.getInputMapping()),
                        entity.getOutputKey(),
                        entity.getOutputSchema(),
                        entity.getSandboxPolicyId()),
                nodeEntity);
    }

    private void applyFields(CodeNodeEntity entity, CodeNode domain) {
        entity.setLanguage(domain.getLanguage().getValue());
        entity.setRuntime(domain.getRuntime());
        entity.setContent(domain.getContent());
        entity.setInputMapping(toObjectMap(domain.getInputMapping()));
        entity.setOutputKey(domain.getOutputKey());
        entity.setOutputSchema(domain.getOutputSchema());
        entity.setSandboxPolicyId(domain.getSandboxPolicyId());
    }

    private Map<String, Object> toObjectMap(Map<String, String> source) {
        if (source == null || source.isEmpty()) {
            return Map.of();
        }
        Map<String, Object> result = new LinkedHashMap<>();
        source.forEach(result::put);
        return result;
    }

    private Map<String, String> toStringMap(Map<String, Object> source) {
        if (source == null || source.isEmpty()) {
            return Map.of();
        }
        Map<String, String> result = new LinkedHashMap<>();
        source.forEach((key, value) -> {
            if (value != null) {
                result.put(key, String.valueOf(value));
            }
        });
        return result;
    }
}
