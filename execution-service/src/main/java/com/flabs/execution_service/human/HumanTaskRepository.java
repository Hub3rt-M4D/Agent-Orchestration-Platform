package com.flabs.execution_service.human;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface HumanTaskRepository extends JpaRepository<HumanTaskEntity, UUID> {

    List<HumanTaskEntity> findByUserIdOrderByCreatedAtDesc(String userId);

    List<HumanTaskEntity> findByUserIdAndStatusOrderByCreatedAtDesc(
            String userId,
            HumanTaskStatus status);

    Optional<HumanTaskEntity> findFirstByWorkflowIdAndNodeIdAndSessionIdAndUserIdAndStatusOrderByCreatedAtDesc(
            UUID workflowId,
            UUID nodeId,
            String sessionId,
            String userId,
            HumanTaskStatus status);
}
