package com.flabs.tools_execution_service.gitlab.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.flabs.tools_execution_service.gitlab.config.GitLabClientConfig;
import com.flabs.tools_execution_service.gitlab.model.BranchSummary;
import com.flabs.tools_execution_service.gitlab.model.CommitSummary;
import com.flabs.tools_execution_service.gitlab.model.CreateBranchRequest;
import com.flabs.tools_execution_service.gitlab.model.DiffSummary;
import com.flabs.tools_execution_service.gitlab.service.BranchService;

@RestController
@RequestMapping("/gitlab/projects/{projectId}")
public class BranchController {

    private final BranchService branchService;
    private final GitLabClientConfig gitLabClientConfig;

    public BranchController(BranchService branchService, GitLabClientConfig gitLabClientConfig) {
        this.branchService = branchService;
        this.gitLabClientConfig = gitLabClientConfig;
    }

    @GetMapping("/branches")
    public ResponseEntity<List<BranchSummary>> listBranches(
            @RequestHeader("X-GitLab-Token") String token,
            @PathVariable Long projectId) throws Exception {
        return ResponseEntity.ok(branchService.listBranches(gitLabClientConfig.gitLabApiFor(token), projectId));
    }

    @GetMapping("/branches/{branchName}")
    public ResponseEntity<BranchSummary> getBranch(
            @RequestHeader("X-GitLab-Token") String token,
            @PathVariable Long projectId,
            @PathVariable String branchName) throws Exception {
        return ResponseEntity.ok(
                branchService.getBranch(gitLabClientConfig.gitLabApiFor(token), projectId, branchName));
    }

    @PostMapping("/branches")
    public ResponseEntity<BranchSummary> createBranch(
            @RequestHeader("X-GitLab-Token") String token,
            @PathVariable Long projectId,
            @RequestBody CreateBranchRequest request) throws Exception {
        return ResponseEntity.ok(
                branchService.createBranch(gitLabClientConfig.gitLabApiFor(token), projectId, request));
    }

    @DeleteMapping("/branches/{branchName}")
    public ResponseEntity<Void> deleteBranch(
            @RequestHeader("X-GitLab-Token") String token,
            @PathVariable Long projectId,
            @PathVariable String branchName) throws Exception {
        branchService.deleteBranch(gitLabClientConfig.gitLabApiFor(token), projectId, branchName);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/commits")
    public ResponseEntity<List<CommitSummary>> listCommits(
            @RequestHeader("X-GitLab-Token") String token,
            @PathVariable Long projectId,
            @RequestParam(required = false) String ref,
            @RequestParam(defaultValue = "20") int limit,
            @RequestParam(required = false) String since,
            @RequestParam(required = false) String until,
            @RequestParam(required = false) String path,
            @RequestParam(required = false) Boolean all,
            @RequestParam(required = false) Boolean withStats,
            @RequestParam(required = false) Boolean firstParent) throws Exception {
        return ResponseEntity.ok(branchService.listCommits(
                gitLabClientConfig.gitLabApiFor(token), projectId, ref, limit,
                since, until, path, all, withStats, firstParent));
    }

    @GetMapping("/commits/{sha}/diff")
    public ResponseEntity<List<DiffSummary>> getCommitDiff(
            @RequestHeader("X-GitLab-Token") String token,
            @PathVariable Long projectId,
            @PathVariable String sha) throws Exception {
        return ResponseEntity.ok(
                branchService.getCommitDiff(gitLabClientConfig.gitLabApiFor(token), projectId, sha));
    }
}
