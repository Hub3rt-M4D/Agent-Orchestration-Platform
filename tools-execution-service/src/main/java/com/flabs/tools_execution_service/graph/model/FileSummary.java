package com.flabs.tools_execution_service.graph.model;

public record FileSummary(
        String id,
        String name,
        Long size,
        String webUrl,
        boolean isFolder,
        String downloadUrl) {
}
