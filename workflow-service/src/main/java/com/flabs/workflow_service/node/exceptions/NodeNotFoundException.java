package com.flabs.workflow_service.node.exceptions;

import java.util.UUID;

import com.flabs.workflow_service.shared.exceptions.ResourceNotFoundException;

public class NodeNotFoundException extends ResourceNotFoundException {
    public NodeNotFoundException(String resource, UUID id) {
        super(resource, id, "NODE_NOT_FOUND");
    }
}