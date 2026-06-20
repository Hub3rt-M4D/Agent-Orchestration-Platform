package com.flabs.tools_execution_service.gitlab.service;

import java.util.List;
import java.util.stream.Collectors;

import org.gitlab4j.api.GitLabApi;
import org.gitlab4j.api.GitLabApiException;
import org.gitlab4j.api.models.Project;
import org.gitlab4j.api.models.ProjectFilter;
import org.gitlab4j.api.models.Visibility;
import org.springframework.stereotype.Service;

import com.flabs.tools_execution_service.gitlab.model.ProjectSummary;

@Service
public class ProjectService {

    public ProjectSummary createProject(
            GitLabApi api,
            String name,
            String description,
            String visibility,
            Boolean initializeWithReadme) throws GitLabApiException {
        Project project = new Project();
        project.setName(name);
        if (description != null) {
            project.setDescription(description);
        }
        if (visibility != null) {
            project.setVisibility(Visibility.valueOf(visibility.toUpperCase()));
        }
        if (Boolean.TRUE.equals(initializeWithReadme)) {
            project.setInitializeWithReadme(true);
        }
        return toSummary(api.getProjectApi().createProject(project));
    }

    public List<ProjectSummary> listProjects(GitLabApi api, String search, int limit) throws GitLabApiException {
        List<Project> projects;
        if (search != null && !search.isBlank()) {
            projects = api.getProjectApi().getProjects(new ProjectFilter().withSearch(search), 1, limit);
        } else {
            projects = api.getProjectApi().getProjects(1, limit);
        }
        return projects.stream().map(this::toSummary).collect(Collectors.toList());
    }

    public ProjectSummary getProject(GitLabApi api, Object projectIdOrPath) throws GitLabApiException {
        return toSummary(api.getProjectApi().getProject(projectIdOrPath));
    }

    private ProjectSummary toSummary(Project p) {
        String namespace = p.getNamespace() != null ? p.getNamespace().getFullPath() : null;
        String visibility = p.getVisibility() != null ? p.getVisibility().toString() : null;
        return new ProjectSummary(p.getId(), p.getName(), p.getDescription(),
                p.getWebUrl(), p.getDefaultBranch(), visibility, namespace);
    }
}
