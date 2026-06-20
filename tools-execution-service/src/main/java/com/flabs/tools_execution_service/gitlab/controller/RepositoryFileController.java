package com.flabs.tools_execution_service.gitlab.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.flabs.tools_execution_service.gitlab.config.GitLabClientConfig;
import com.flabs.tools_execution_service.gitlab.model.CreateFileRequest;
import com.flabs.tools_execution_service.gitlab.model.RepoFileSummary;
import com.flabs.tools_execution_service.gitlab.model.UpdateFileRequest;
import com.flabs.tools_execution_service.gitlab.service.RepositoryFileService;

@RestController
@RequestMapping("/gitlab/projects/{projectId}/files")
public class RepositoryFileController {

    private final RepositoryFileService repositoryFileService;
    private final GitLabClientConfig gitLabClientConfig;

    public RepositoryFileController(RepositoryFileService repositoryFileService, GitLabClientConfig gitLabClientConfig) {
        this.repositoryFileService = repositoryFileService;
        this.gitLabClientConfig = gitLabClientConfig;
    }

    @GetMapping
    public ResponseEntity<RepoFileSummary> getFile(
            @RequestHeader("X-GitLab-Token") String token,
            @PathVariable Long projectId,
            @RequestParam String filePath,
            @RequestParam(defaultValue = "main") String ref) throws Exception {
        return ResponseEntity.ok(
                repositoryFileService.getFile(gitLabClientConfig.gitLabApiFor(token), projectId, filePath, ref));
    }

    @PostMapping
    public ResponseEntity<RepoFileSummary> createFile(
            @RequestHeader("X-GitLab-Token") String token,
            @PathVariable Long projectId,
            @RequestBody CreateFileRequest request) throws Exception {
        return ResponseEntity.ok(
                repositoryFileService.createFile(gitLabClientConfig.gitLabApiFor(token), projectId, request));
    }

    @PutMapping
    public ResponseEntity<RepoFileSummary> updateFile(
            @RequestHeader("X-GitLab-Token") String token,
            @PathVariable Long projectId,
            @RequestBody UpdateFileRequest request) throws Exception {
        return ResponseEntity.ok(
                repositoryFileService.updateFile(gitLabClientConfig.gitLabApiFor(token), projectId, request));
    }
}
