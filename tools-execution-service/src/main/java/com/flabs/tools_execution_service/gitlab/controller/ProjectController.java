package com.flabs.tools_execution_service.gitlab.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.flabs.tools_execution_service.gitlab.config.GitLabClientConfig;
import com.flabs.tools_execution_service.gitlab.model.ProjectSummary;
import com.flabs.tools_execution_service.gitlab.service.ProjectService;

@RestController
@RequestMapping("/gitlab/projects")
public class ProjectController {

    private final ProjectService projectService;
    private final GitLabClientConfig gitLabClientConfig;

    public ProjectController(ProjectService projectService, GitLabClientConfig gitLabClientConfig) {
        this.projectService = projectService;
        this.gitLabClientConfig = gitLabClientConfig;
    }

    @GetMapping
    public ResponseEntity<List<ProjectSummary>> listProjects(
            @RequestHeader("X-GitLab-Token") String token,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "20") int limit) throws Exception {
        return ResponseEntity.ok(projectService.listProjects(gitLabClientConfig.gitLabApiFor(token), search, limit));
    }

    @GetMapping("/{projectId}")
    public ResponseEntity<ProjectSummary> getProject(
            @RequestHeader("X-GitLab-Token") String token,
            @PathVariable Long projectId) throws Exception {
        return ResponseEntity.ok(projectService.getProject(gitLabClientConfig.gitLabApiFor(token), projectId));
    }

    @GetMapping("/path/{namespace}/{name}")
    public ResponseEntity<ProjectSummary> getProjectByPath(
            @RequestHeader("X-GitLab-Token") String token,
            @PathVariable String namespace,
            @PathVariable String name) throws Exception {
        return ResponseEntity.ok(
                projectService.getProject(gitLabClientConfig.gitLabApiFor(token), namespace + "/" + name));
    }
}
