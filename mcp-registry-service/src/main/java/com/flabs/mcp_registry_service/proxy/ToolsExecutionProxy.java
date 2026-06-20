package com.flabs.mcp_registry_service.proxy;

import java.util.List;
import java.util.Map;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "tools-execution-service", url = "${tools-execution-service.url:}")
public interface ToolsExecutionProxy {

    @GetMapping("/gitlab/projects")
    List<ProjectSummary> listGitLabProjects(
            @RequestHeader("X-GitLab-Token") String token,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "20") int limit);

    @GetMapping("/gitlab/projects/{projectId}/files")
    RepoFileSummary getGitLabFile(
            @RequestHeader("X-GitLab-Token") String token,
            @PathVariable Long projectId,
            @RequestParam String filePath,
            @RequestParam(defaultValue = "main") String ref);

    @PostMapping("/gitlab/projects/{projectId}/branches")
    Object createGitLabBranch(
            @RequestHeader("X-GitLab-Token") String token,
            @PathVariable Long projectId,
            @RequestBody GitLabBranchRequest request);

    @PostMapping("/gitlab/projects/{projectId}/files")
    Object createGitLabFile(
            @RequestHeader("X-GitLab-Token") String token,
            @PathVariable Long projectId,
            @RequestBody GitLabFileRequest request);

    @PutMapping("/gitlab/projects/{projectId}/files")
    Object updateGitLabFile(
            @RequestHeader("X-GitLab-Token") String token,
            @PathVariable Long projectId,
            @RequestBody GitLabFileRequest request);

    @PostMapping("/tools/{toolName}")
    Object executeTool(
            @PathVariable String toolName,
            @RequestHeader(value = "X-Tool-Token", required = false) String token,
            @RequestBody Map<String, Object> arguments);

    record ProjectSummary(
            Long id,
            String name,
            String description,
            String webUrl,
            String defaultBranch,
            String visibility,
            String namespace) {
    }

    record RepoFileSummary(
            String filePath,
            String ref,
            String content,
            String encoding,
            Integer size,
            String lastCommitId) {
    }

    record GitLabBranchRequest(
            String branchName,
            String ref) {
    }

    record GitLabFileRequest(
            String filePath,
            String content,
            String commitMessage,
            String branchName) {
    }
}
