package com.flabs.workflow_service.schema.persistence.repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.flabs.workflow_service.schema.persistence.entity.NodeSchemaEntity;

@Repository
public interface NodeSchemaRepository extends JpaRepository<NodeSchemaEntity, UUID> {

    List<NodeSchemaEntity> findAllByOrderByCreatedAtDesc();

    List<NodeSchemaEntity> findByDepartmentInOrderByCreatedAtDesc(Collection<String> departments);
}
