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
import com.flabs.tools_execution_service.gitlab.model.CreateMergeRequestRequest;
import com.flabs.tools_execution_service.gitlab.model.DiffSummary;
import com.flabs.tools_execution_service.gitlab.model.MergeRequestSummary;
import com.flabs.tools_execution_service.gitlab.model.UpdateMergeRequestRequest;
import com.flabs.tools_execution_service.gitlab.service.MergeRequestService;

@RestController
@RequestMapping("/gitlab/projects/{projectId}/mergerequests")
public class MergeRequestController {

    private final MergeRequestService mergeRequestService;
    private final GitLabClientConfig gitLabClientConfig;

    public MergeRequestController(MergeRequestService mergeRequestService, GitLabClientConfig gitLabClientConfig) {
        this.mergeRequestService = mergeRequestService;
        this.gitLabClientConfig = gitLabClientConfig;
    }

    @GetMapping
    public ResponseEntity<List<MergeRequestSummary>> listMergeRequests(
            @RequestHeader("X-GitLab-Token") String token,
            @PathVariable Long projectId,
            @RequestParam(required = false) String state,
            @RequestParam(defaultValue = "20") int limit) throws Exception {
        return ResponseEntity.ok(mergeRequestService.listMergeRequests(
                gitLabClientConfig.gitLabApiFor(token), projectId, state, limit));
    }

    @GetMapping("/{mrIid}")
    public ResponseEntity<MergeRequestSummary> getMergeRequest(
            @RequestHeader("X-GitLab-Token") String token,
            @PathVariable Long projectId,
            @PathVariable Long mrIid) throws Exception {
        return ResponseEntity.ok(mergeRequestService.getMergeRequest(
                gitLabClientConfig.gitLabApiFor(token), projectId, mrIid));
    }

    @GetMapping("/{mrIid}/diff")
    public ResponseEntity<List<DiffSummary>> getMergeRequestDiff(
            @RequestHeader("X-GitLab-Token") String token,
            @PathVariable Long projectId,
            @PathVariable Long mrIid) throws Exception {
        return ResponseEntity.ok(mergeRequestService.getMergeRequestDiff(
                gitLabClientConfig.gitLabApiFor(token), projectId, mrIid));
    }

    @PostMapping
    public ResponseEntity<MergeRequestSummary> createMergeRequest(
            @RequestHeader("X-GitLab-Token") String token,
            @PathVariable Long projectId,
            @RequestBody CreateMergeRequestRequest request) throws Exception {
        return ResponseEntity.ok(mergeRequestService.createMergeRequest(
                gitLabClientConfig.gitLabApiFor(token), projectId, request));
    }

    @PatchMapping("/{mrIid}")
    public ResponseEntity<MergeRequestSummary> updateMergeRequest(
            @RequestHeader("X-GitLab-Token") String token,
            @PathVariable Long projectId,
            @PathVariable Long mrIid,
            @RequestBody UpdateMergeRequestRequest request) throws Exception {
        return ResponseEntity.ok(mergeRequestService.updateMergeRequest(
                gitLabClientConfig.gitLabApiFor(token), projectId, mrIid, request));
    }

    @PostMapping("/{mrIid}/merge")
    public ResponseEntity<MergeRequestSummary> mergeMergeRequest(
            @RequestHeader("X-GitLab-Token") String token,
            @PathVariable Long projectId,
            @PathVariable Long mrIid) throws Exception {
        return ResponseEntity.ok(mergeRequestService.mergeMergeRequest(
                gitLabClientConfig.gitLabApiFor(token), projectId, mrIid));
    }

    @PostMapping("/{mrIid}/comments")
    public ResponseEntity<CommentSummary> addComment(
            @RequestHeader("X-GitLab-Token") String token,
            @PathVariable Long projectId,
            @PathVariable Long mrIid,
            @RequestBody AddCommentRequest request) throws Exception {
        return ResponseEntity.ok(mergeRequestService.addComment(
                gitLabClientConfig.gitLabApiFor(token), projectId, mrIid, request));
    }

    @GetMapping("/{mrIid}/comments")
    public ResponseEntity<List<CommentSummary>> listComments(
            @RequestHeader("X-GitLab-Token") String token,
            @PathVariable Long projectId,
            @PathVariable Long mrIid) throws Exception {
        return ResponseEntity.ok(mergeRequestService.listComments(
                gitLabClientConfig.gitLabApiFor(token), projectId, mrIid));
    }
}
