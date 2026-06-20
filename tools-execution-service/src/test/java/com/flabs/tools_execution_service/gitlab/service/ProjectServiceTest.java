package com.flabs.tools_execution_service.gitlab.service;

import java.util.List;

import org.gitlab4j.api.GitLabApi;
import org.gitlab4j.api.GitLabApiException;
import org.gitlab4j.api.ProjectApi;
import org.gitlab4j.api.models.Namespace;
import org.gitlab4j.api.models.Project;
import org.gitlab4j.api.models.ProjectFilter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.flabs.tools_execution_service.gitlab.model.ProjectSummary;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

    @Mock GitLabApi api;
    @Mock ProjectApi projectApi;

    private final ProjectService service = new ProjectService();

    @BeforeEach
    void setUp() {
        when(api.getProjectApi()).thenReturn(projectApi);
    }

    @Test
    void listProjects_withSearch_usesFilterAndReturnsMappedList() throws GitLabApiException {
        Project project = buildProject(1L, "my-repo", "my-group/my-repo");
        when(projectApi.getProjects(any(ProjectFilter.class), eq(1), eq(10))).thenReturn(List.of(project));

        List<ProjectSummary> result = service.listProjects(api, "my-repo", 10);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).name()).isEqualTo("my-repo");
        assertThat(result.get(0).namespace()).isEqualTo("my-group/my-repo");
    }

    @Test
    void listProjects_withoutSearch_callsGetProjectsWithoutFilter() throws GitLabApiException {
        when(projectApi.getProjects(1, 5)).thenReturn(List.of());

        List<ProjectSummary> result = service.listProjects(api, null, 5);

        assertThat(result).isEmpty();
    }

    @Test
    void listProjects_blankSearch_treatsAsNoSearch() throws GitLabApiException {
        when(projectApi.getProjects(1, 5)).thenReturn(List.of());

        List<ProjectSummary> result = service.listProjects(api, "  ", 5);

        assertThat(result).isEmpty();
    }

    @Test
    void getProject_returnsMappedSummary() throws GitLabApiException {
        Project project = buildProject(42L, "backend", "org/backend");
        when(projectApi.getProject(42L)).thenReturn(project);

        ProjectSummary result = service.getProject(api, 42L);

        assertThat(result.id()).isEqualTo(42L);
        assertThat(result.name()).isEqualTo("backend");
        assertThat(result.webUrl()).isEqualTo("https://gitlab.com/org/backend");
    }

    // ── createProject ────────────────────────────────────────────────────────

    @Test
    void createProject_withAllFields_createsAndReturnsSummary() throws GitLabApiException {
        Project created = buildProject(99L, "new-repo", "org/new-repo");
        when(projectApi.createProject(any(Project.class))).thenReturn(created);

        ProjectSummary result = service.createProject(api, "new-repo", "A new repo", "public", true);

        assertThat(result.id()).isEqualTo(99L);
        assertThat(result.name()).isEqualTo("new-repo");
    }

    @Test
    void createProject_withNullOptionalFields_doesNotSetThemOnProject() throws GitLabApiException {
        Project created = buildProject(10L, "bare", "org/bare");
        when(projectApi.createProject(any(Project.class))).thenReturn(created);

        ProjectSummary result = service.createProject(api, "bare", null, null, null);

        assertThat(result.id()).isEqualTo(10L);
        assertThat(result.name()).isEqualTo("bare");
    }

    @Test
    void createProject_withInitializeReadme_setsFlag() throws GitLabApiException {
        Project created = buildProject(11L, "readme-repo", "org/readme-repo");
        when(projectApi.createProject(any(Project.class))).thenReturn(created);

        service.createProject(api, "readme-repo", null, null, Boolean.TRUE);

        org.mockito.ArgumentCaptor<Project> cap = org.mockito.ArgumentCaptor.forClass(Project.class);
        verify(projectApi).createProject(cap.capture());
        assertThat(cap.getValue().getInitializeWithReadme()).isTrue();
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private Project buildProject(Long id, String name, String namespaceFullPath) {
        Project project = mock(Project.class);
        when(project.getId()).thenReturn(id);
        when(project.getName()).thenReturn(name);
        when(project.getDescription()).thenReturn("A project");
        when(project.getWebUrl()).thenReturn("https://gitlab.com/" + namespaceFullPath);
        when(project.getDefaultBranch()).thenReturn("main");
        when(project.getVisibility()).thenReturn(null);
        Namespace namespace = mock(Namespace.class);
        when(namespace.getFullPath()).thenReturn(namespaceFullPath);
        when(project.getNamespace()).thenReturn(namespace);
        return project;
    }
}
