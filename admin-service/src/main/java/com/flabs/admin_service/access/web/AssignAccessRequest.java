package com.flabs.admin_service.access.web;

import java.time.LocalDateTime;
import java.util.UUID;

public class AssignAccessRequest {

    private UUID assignedBy;
    private LocalDateTime expiresAt;

    public UUID getAssignedBy() {
        return assignedBy;
    }

    public void setAssignedBy(UUID assignedBy) {
        this.assignedBy = assignedBy;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
    }
}
