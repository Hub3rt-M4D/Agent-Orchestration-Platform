package com.flabs.execution_service.history;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkflowExecutionRepository extends JpaRepository<WorkflowExecutionEntity, UUID> {

    List<WorkflowExecutionEntity> findAllByOrderByStartedAtDesc(Pageable pageable);

    List<WorkflowExecutionEntity> findByWorkflowIdOrderByStartedAtDesc(UUID workflowId, Pageable pageable);

    List<WorkflowExecutionEntity> findByWorkflowIdAndUserIdOrderByStartedAtDesc(
            UUID workflowId,
            String userId,
            Pageable pageable);

    List<WorkflowExecutionEntity> findByUserIdOrderByStartedAtDesc(String userId, Pageable pageable);

    Optional<WorkflowExecutionEntity> findFirstByWorkflowIdAndSessionIdAndUserIdAndStatusOrderByStartedAtDesc(
            UUID workflowId,
            String sessionId,
            String userId,
            WorkflowExecutionStatus status);
}
