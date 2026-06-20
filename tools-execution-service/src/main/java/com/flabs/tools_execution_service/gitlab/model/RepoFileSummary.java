package com.flabs.tools_execution_service.gitlab.model;

public record RepoFileSummary(
        String filePath,
        String ref,
        String content,
        String encoding,
        Integer size,
        String lastCommitId) {
}
