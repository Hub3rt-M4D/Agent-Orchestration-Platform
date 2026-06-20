package com.flabs.tools_execution_service.gitlab.model;

public record CreateFileRequest(
        String filePath,
        String content,
        String commitMessage,
        String branchName) {
}
