package com.flabs.tools_execution_service.gitlab.service;

import java.util.List;
import java.util.Map;

import org.gitlab4j.api.GitLabApi;
import org.gitlab4j.api.GitLabApiException;
import org.gitlab4j.api.JobApi;
import org.gitlab4j.api.PipelineApi;
import org.gitlab4j.api.models.Job;
import org.gitlab4j.api.models.Pipeline;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.flabs.tools_execution_service.gitlab.model.JobSummary;
import com.flabs.tools_execution_service.gitlab.model.PipelineSummary;
import com.flabs.tools_execution_service.gitlab.model.TriggerPipelineRequest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@MockitoSettings(strictness = Strictness.LENIENT)
@ExtendWith(MockitoExtension.class)
class PipelineServiceTest {

    @Mock
    GitLabApi api;
    @Mock
    PipelineApi pipelineApi;
    @Mock
    JobApi jobApi;

    private final PipelineService service = new PipelineService();

    @BeforeEach
    void setUp() {
        when(api.getPipelineApi()).thenReturn(pipelineApi);
        when(api.getJobApi()).thenReturn(jobApi);
    }

    @Test
    void listPipelines_returnsMappedPipelineList() throws GitLabApiException {
        Pipeline pipeline = buildPipeline(1L, "main", "abc123");
        when(pipelineApi.getPipelines(10L, 1, 20)).thenReturn(List.of(pipeline));

        List<PipelineSummary> result = service.listPipelines(api, 10L, 20);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).id()).isEqualTo(1L);
        assertThat(result.get(0).ref()).isEqualTo("main");
        assertThat(result.get(0).sha()).isEqualTo("abc123");
    }

    @Test
    void getPipeline_returnsMappedSummary() throws GitLabApiException {
        Pipeline pipeline = buildPipeline(5L, "feature/x", "def456");
        when(pipelineApi.getPipeline(10L, 5L)).thenReturn(pipeline);

        PipelineSummary result = service.getPipeline(api, 10L, 5L);

        assertThat(result.id()).isEqualTo(5L);
        assertThat(result.ref()).isEqualTo("feature/x");
    }

    @Test
    void triggerPipeline_withVariables_createsAndReturnsSummary() throws GitLabApiException {
        Pipeline pipeline = buildPipeline(3L, "main", "ghi789");
        when(pipelineApi.createPipeline(eq(10L), eq("main"), anyList())).thenReturn(pipeline);

        TriggerPipelineRequest request = new TriggerPipelineRequest("main", Map.of("ENV", "prod"));
        PipelineSummary result = service.triggerPipeline(api, 10L, request);

        assertThat(result.id()).isEqualTo(3L);
    }

    @Test
    void triggerPipeline_noVariables_createsWithEmptyList() throws GitLabApiException {
        Pipeline pipeline = buildPipeline(4L, "develop", "jkl012");
        when(pipelineApi.createPipeline(eq(10L), eq("develop"), anyList())).thenReturn(pipeline);

        service.triggerPipeline(api, 10L, new TriggerPipelineRequest("develop", null));

        assertThat(pipeline.getId()).isEqualTo(4L);
    }

    @Test
    void listPipelineJobs_returnsMappedJobList() throws GitLabApiException {
        Job job = buildJob(10L, "test", "test-stage");
        when(jobApi.getJobsForPipeline(10L, 1L)).thenReturn(List.of(job));

        List<JobSummary> result = service.listPipelineJobs(api, 10L, 1L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).id()).isEqualTo(10L);
        assertThat(result.get(0).name()).isEqualTo("test");
        assertThat(result.get(0).stage()).isEqualTo("test-stage");
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private Pipeline buildPipeline(Long id, String ref, String sha) {
        Pipeline pipeline = mock(Pipeline.class);
        when(pipeline.getId()).thenReturn(id);
        when(pipeline.getStatus()).thenReturn(null);
        when(pipeline.getRef()).thenReturn(ref);
        when(pipeline.getSha()).thenReturn(sha);
        when(pipeline.getWebUrl()).thenReturn("https://gitlab.com/pipelines/" + id);
        when(pipeline.getCreatedAt()).thenReturn(null);
        return pipeline;
    }

    private Job buildJob(Long id, String name, String stage) {
        Job job = mock(Job.class);
        when(job.getId()).thenReturn(id);
        when(job.getName()).thenReturn(name);
        when(job.getStatus()).thenReturn(null);
        when(job.getStage()).thenReturn(stage);
        when(job.getWebUrl()).thenReturn("https://gitlab.com/jobs/" + id);
        when(job.getCreatedAt()).thenReturn(null);
        return job;
    }
}
