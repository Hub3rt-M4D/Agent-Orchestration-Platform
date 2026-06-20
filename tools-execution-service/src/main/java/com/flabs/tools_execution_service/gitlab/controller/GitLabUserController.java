package com.flabs.tools_execution_service.gitlab.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.flabs.tools_execution_service.gitlab.config.GitLabClientConfig;
import com.flabs.tools_execution_service.gitlab.model.GitLabUserSummary;
import com.flabs.tools_execution_service.gitlab.service.GitLabUserService;

@RestController
@RequestMapping("/gitlab/users")
public class GitLabUserController {

    private final GitLabUserService gitLabUserService;
    private final GitLabClientConfig gitLabClientConfig;

    public GitLabUserController(GitLabUserService gitLabUserService, GitLabClientConfig gitLabClientConfig) {
        this.gitLabUserService = gitLabUserService;
        this.gitLabClientConfig = gitLabClientConfig;
    }

    @GetMapping("/me")
    public ResponseEntity<GitLabUserSummary> getCurrentUser(
            @RequestHeader("X-GitLab-Token") String token) throws Exception {
        return ResponseEntity.ok(gitLabUserService.getCurrentUser(gitLabClientConfig.gitLabApiFor(token)));
    }

    @GetMapping("/search")
    public ResponseEntity<List<GitLabUserSummary>> searchUsers(
            @RequestHeader("X-GitLab-Token") String token,
            @RequestParam String q) throws Exception {
        return ResponseEntity.ok(gitLabUserService.searchUsers(gitLabClientConfig.gitLabApiFor(token), q));
    }
}
