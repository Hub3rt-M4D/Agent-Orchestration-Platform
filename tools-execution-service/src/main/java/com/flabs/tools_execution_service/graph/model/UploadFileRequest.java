package com.flabs.tools_execution_service.graph.model;

public record UploadFileRequest(
        String fileName,
        String base64Content,
        String parentFolderId) {
}
