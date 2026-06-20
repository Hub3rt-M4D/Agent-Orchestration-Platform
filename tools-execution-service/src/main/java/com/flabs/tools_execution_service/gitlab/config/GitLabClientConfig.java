package com.flabs.tools_execution_service.gitlab.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import org.gitlab4j.api.GitLabApi;

@Component
public class GitLabClientConfig {

    @Value("${gitlab.host-url:https://gitlab.com}")
    private String hostUrl;

    public GitLabApi gitLabApiFor(String token) {
        return new GitLabApi(hostUrl, token);
    }
}
