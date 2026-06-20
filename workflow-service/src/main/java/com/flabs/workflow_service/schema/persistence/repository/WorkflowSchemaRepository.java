package com.flabs.workflow_service.schema.persistence.repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.flabs.workflow_service.schema.persistence.entity.WorkflowSchemaEntity;

@Repository
public interface WorkflowSchemaRepository extends JpaRepository<WorkflowSchemaEntity, UUID> {

    List<WorkflowSchemaEntity> findAllByOrderByCreatedAtDesc();

    List<WorkflowSchemaEntity> findByDepartmentInOrderByCreatedAtDesc(Collection<String> departments);
}
