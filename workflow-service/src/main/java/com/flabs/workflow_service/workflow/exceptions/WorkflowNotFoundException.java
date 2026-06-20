package com.flabs.workflow_service.workflow.exceptions;

import java.util.UUID;

import com.flabs.workflow_service.shared.exceptions.ResourceNotFoundException;

public class WorkflowNotFoundException extends ResourceNotFoundException {
    public WorkflowNotFoundException(String resource, UUID id) {
        super(resource, id, "WORKFLOW_NOT_FOUND");
    }
}