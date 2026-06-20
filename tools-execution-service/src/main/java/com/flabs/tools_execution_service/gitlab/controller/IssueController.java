package com.flabs.tools_execution_service.gitlab.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.flabs.tools_execution_service.gitlab.config.GitLabClientConfig;
import com.flabs.tools_execution_service.gitlab.model.AddCommentRequest;
import com.flabs.tools_execution_service.gitlab.model.CommentSummary;
import com.flabs.tools_execution_service.gitlab.model.CreateIssueRequest;
import com.flabs.tools_execution_service.gitlab.model.IssueSummary;
import com.flabs.tools_execution_service.gitlab.model.UpdateIssueRequest;
import com.flabs.tools_execution_service.gitlab.service.IssueService;

@RestController
@RequestMapping("/gitlab/projects/{projectId}/issues")
public class IssueController {

    private final IssueService issueService;
    private final GitLabClientConfig gitLabClientConfig;

    public IssueController(IssueService issueService, GitLabClientConfig gitLabClientConfig) {
        this.issueService = issueService;
        this.gitLabClientConfig = gitLabClientConfig;
    }

    @GetMapping
    public ResponseEntity<List<IssueSummary>> listIssues(
            @RequestHeader("X-GitLab-Token") String token,
            @PathVariable Long projectId,
            @RequestParam(required = false) String state,
            @RequestParam(defaultValue = "20") int limit) throws Exception {
        return ResponseEntity.ok(
                issueService.listIssues(gitLabClientConfig.gitLabApiFor(token), projectId, state, limit));
    }

    @GetMapping("/{issueIid}")
    public ResponseEntity<IssueSummary> getIssue(
            @RequestHeader("X-GitLab-Token") String token,
            @PathVariable Long projectId,
            @PathVariable Long issueIid) throws Exception {
        return ResponseEntity.ok(issueService.getIssue(gitLabClientConfig.gitLabApiFor(token), projectId, issueIid));
    }

    @PostMapping
    public ResponseEntity<IssueSummary> createIssue(
            @RequestHeader("X-GitLab-Token") String token,
            @PathVariable Long projectId,
            @RequestBody CreateIssueRequest request) throws Exception {
        return ResponseEntity.ok(
                issueService.createIssue(gitLabClientConfig.gitLabApiFor(token), projectId, request));
    }

    @PatchMapping("/{issueIid}")
    public ResponseEntity<IssueSummary> updateIssue(
            @RequestHeader("X-GitLab-Token") String token,
            @PathVariable Long projectId,
            @PathVariable Long issueIid,
            @RequestBody UpdateIssueRequest request) throws Exception {
        return ResponseEntity.ok(
                issueService.updateIssue(gitLabClientConfig.gitLabApiFor(token), projectId, issueIid, request));
    }

    @PostMapping("/{issueIid}/comments")
    public ResponseEntity<CommentSummary> addComment(
            @RequestHeader("X-GitLab-Token") String token,
            @PathVariable Long projectId,
            @PathVariable Long issueIid,
            @RequestBody AddCommentRequest request) throws Exception {
        return ResponseEntity.ok(
                issueService.addComment(gitLabClientConfig.gitLabApiFor(token), projectId, issueIid, request));
    }

    @GetMapping("/{issueIid}/comments")
    public ResponseEntity<List<CommentSummary>> listComments(
            @RequestHeader("X-GitLab-Token") String token,
            @PathVariable Long projectId,
            @PathVariable Long issueIid) throws Exception {
        return ResponseEntity.ok(
                issueService.listComments(gitLabClientConfig.gitLabApiFor(token), projectId, issueIid));
    }
}
