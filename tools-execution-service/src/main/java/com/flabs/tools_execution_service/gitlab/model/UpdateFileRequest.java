package com.flabs.tools_execution_service.gitlab.model;

public record UpdateFileRequest(
        String filePath,
        String content,
        String commitMessage,
        String branchName) {
}
