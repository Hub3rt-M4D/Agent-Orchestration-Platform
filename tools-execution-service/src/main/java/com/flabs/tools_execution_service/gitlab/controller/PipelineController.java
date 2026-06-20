package com.flabs.tools_execution_service.gitlab.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.flabs.tools_execution_service.gitlab.config.GitLabClientConfig;
import com.flabs.tools_execution_service.gitlab.model.JobSummary;
import com.flabs.tools_execution_service.gitlab.model.PipelineSummary;
import com.flabs.tools_execution_service.gitlab.model.TriggerPipelineRequest;
import com.flabs.tools_execution_service.gitlab.service.PipelineService;

@RestController
@RequestMapping("/gitlab/projects/{projectId}/pipelines")
public class PipelineController {

    private final PipelineService pipelineService;
    private final GitLabClientConfig gitLabClientConfig;

    public PipelineController(PipelineService pipelineService, GitLabClientConfig gitLabClientConfig) {
        this.pipelineService = pipelineService;
        this.gitLabClientConfig = gitLabClientConfig;
    }

    @GetMapping
    public ResponseEntity<List<PipelineSummary>> listPipelines(
            @RequestHeader("X-GitLab-Token") String token,
            @PathVariable Long projectId,
            @RequestParam(defaultValue = "20") int limit) throws Exception {
        return ResponseEntity.ok(
                pipelineService.listPipelines(gitLabClientConfig.gitLabApiFor(token), projectId, limit));
    }

    @GetMapping("/{pipelineId}")
    public ResponseEntity<PipelineSummary> getPipeline(
            @RequestHeader("X-GitLab-Token") String token,
            @PathVariable Long projectId,
            @PathVariable Long pipelineId) throws Exception {
        return ResponseEntity.ok(
                pipelineService.getPipeline(gitLabClientConfig.gitLabApiFor(token), projectId, pipelineId));
    }

    @PostMapping
    public ResponseEntity<PipelineSummary> triggerPipeline(
            @RequestHeader("X-GitLab-Token") String token,
            @PathVariable Long projectId,
            @RequestBody TriggerPipelineRequest request) throws Exception {
        return ResponseEntity.ok(
                pipelineService.triggerPipeline(gitLabClientConfig.gitLabApiFor(token), projectId, request));
    }

    @GetMapping("/{pipelineId}/jobs")
    public ResponseEntity<List<JobSummary>> listPipelineJobs(
            @RequestHeader("X-GitLab-Token") String token,
            @PathVariable Long projectId,
            @PathVariable Long pipelineId) throws Exception {
        return ResponseEntity.ok(
                pipelineService.listPipelineJobs(gitLabClientConfig.gitLabApiFor(token), projectId, pipelineId));
    }
}
