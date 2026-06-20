package com.flabs.workflow_service.workflow.persistence.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.flabs.workflow_service.workflow.persistence.entity.WorkflowEntity;

public interface WorkflowRepository extends JpaRepository<WorkflowEntity, UUID> {
}
