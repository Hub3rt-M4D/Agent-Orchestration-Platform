package com.flabs.execution_service.model.compiled;

import java.util.UUID;

public record CompiledEdge(
        UUID from,
        UUID to,
        String condition,
        String label) {
}
