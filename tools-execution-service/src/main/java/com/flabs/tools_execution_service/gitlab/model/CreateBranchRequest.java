package com.flabs.tools_execution_service.gitlab.model;

public record CreateBranchRequest(
        String branchName,
        String ref) {
}
