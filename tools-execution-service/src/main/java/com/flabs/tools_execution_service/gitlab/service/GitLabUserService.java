package com.flabs.tools_execution_service.gitlab.service;

import java.util.List;
import java.util.stream.Collectors;

import org.gitlab4j.api.GitLabApi;
import org.gitlab4j.api.GitLabApiException;
import org.gitlab4j.api.models.User;
import org.springframework.stereotype.Service;

import com.flabs.tools_execution_service.gitlab.model.GitLabUserSummary;

@Service
public class GitLabUserService {

    public GitLabUserSummary getCurrentUser(GitLabApi api) throws GitLabApiException {
        return toSummary(api.getUserApi().getCurrentUser());
    }

    public List<GitLabUserSummary> searchUsers(GitLabApi api, String query) throws GitLabApiException {
        return api.getUserApi().findUsers(query).stream()
                .map(this::toSummary)
                .collect(Collectors.toList());
    }

    private GitLabUserSummary toSummary(User u) {
        return new GitLabUserSummary(u.getId(), u.getUsername(), u.getName(),
                u.getEmail(), u.getWebUrl(), u.getAvatarUrl());
    }
}
