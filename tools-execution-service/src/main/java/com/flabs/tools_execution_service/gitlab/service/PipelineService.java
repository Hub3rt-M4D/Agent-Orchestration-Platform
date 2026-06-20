package com.flabs.tools_execution_service.gitlab.service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.gitlab4j.api.GitLabApi;
import org.gitlab4j.api.GitLabApiException;
import org.gitlab4j.api.models.Job;
import org.gitlab4j.api.models.Pipeline;
import org.gitlab4j.api.models.Variable;
import org.springframework.stereotype.Service;

import com.flabs.tools_execution_service.gitlab.model.JobSummary;
import com.flabs.tools_execution_service.gitlab.model.PipelineSummary;
import com.flabs.tools_execution_service.gitlab.model.TriggerPipelineRequest;

@Service
public class PipelineService {

    public List<PipelineSummary> listPipelines(GitLabApi api, Long projectId, int limit) throws GitLabApiException {
        return api.getPipelineApi().getPipelines(projectId, 1, limit).stream()
                .map(this::toSummary)
                .collect(Collectors.toList());
    }

    public PipelineSummary getPipeline(GitLabApi api, Long projectId, Long pipelineId) throws GitLabApiException {
        return toSummary(api.getPipelineApi().getPipeline(projectId, pipelineId));
    }

    public PipelineSummary triggerPipeline(GitLabApi api, Long projectId, TriggerPipelineRequest request)
            throws GitLabApiException {
        List<Variable> variables = buildVariables(request.variables());
        Pipeline pipeline = api.getPipelineApi().createPipeline(projectId, request.ref(), variables);
        return toSummary(pipeline);
    }

    public List<JobSummary> listPipelineJobs(GitLabApi api, Long projectId, Long pipelineId)
            throws GitLabApiException {
        return api.getJobApi().getJobsForPipeline(projectId, pipelineId).stream()
                .map(this::toJobSummary)
                .collect(Collectors.toList());
    }

    private List<Variable> buildVariables(Map<String, String> vars) {
        if (vars == null || vars.isEmpty()) return Collections.emptyList();
        return vars.entrySet().stream().map(e -> {
            Variable v = new Variable();
            v.setKey(e.getKey());
            v.setValue(e.getValue());
            return v;
        }).collect(Collectors.toList());
    }

    private PipelineSummary toSummary(Pipeline p) {
        String status = p.getStatus() != null ? p.getStatus().toString() : null;
        String createdAt = p.getCreatedAt() != null ? p.getCreatedAt().toString() : null;
        return new PipelineSummary(p.getId(), status, p.getRef(), p.getSha(), p.getWebUrl(), createdAt);
    }

    private JobSummary toJobSummary(Job j) {
        String status = j.getStatus() != null ? j.getStatus().toString() : null;
        String createdAt = j.getCreatedAt() != null ? j.getCreatedAt().toString() : null;
        return new JobSummary(j.getId(), j.getName(), status, j.getStage(), j.getWebUrl(), createdAt);
    }
}
