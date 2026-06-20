package com.flabs.tools_execution_service.gitlab.service;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.gitlab4j.models.Constants;
import org.gitlab4j.api.GitLabApi;
import org.gitlab4j.api.GitLabApiException;
import org.gitlab4j.api.models.RepositoryFile;
import org.gitlab4j.api.models.RepositoryFileResponse;
import org.springframework.stereotype.Service;

import com.flabs.tools_execution_service.gitlab.model.CreateFileRequest;
import com.flabs.tools_execution_service.gitlab.model.RepoFileSummary;
import com.flabs.tools_execution_service.gitlab.model.UpdateFileRequest;

@Service
public class RepositoryFileService {

    public RepoFileSummary getFile(GitLabApi api, Long projectId, String filePath, String ref)
            throws GitLabApiException {
        RepositoryFile file = api.getRepositoryFileApi().getFile(projectId, filePath, ref);
        String content = file.getContent() != null
                ? new String(Base64.getDecoder().decode(file.getContent()), StandardCharsets.UTF_8)
                : null;
        String encoding = file.getEncoding() != null ? file.getEncoding().toValue() : null;
        return new RepoFileSummary(file.getFilePath(), ref, content,
                encoding, file.getSize(), file.getLastCommitId());
    }

    public RepoFileSummary createFile(GitLabApi api, Long projectId, CreateFileRequest request)
            throws GitLabApiException {
        RepositoryFile file = new RepositoryFile();
        file.setFilePath(request.filePath());
        file.setContent(Base64.getEncoder().encodeToString(
                request.content().getBytes(StandardCharsets.UTF_8)));
        file.setEncoding(Constants.Encoding.BASE64);
        RepositoryFileResponse result = api.getRepositoryFileApi()
                .createFile(projectId, file, request.branchName(), request.commitMessage());
        return new RepoFileSummary(result.getFilePath(), result.getBranch(),
                request.content(), "base64", null, null);
    }

    public RepoFileSummary updateFile(GitLabApi api, Long projectId, UpdateFileRequest request)
            throws GitLabApiException {
        RepositoryFile file = new RepositoryFile();
        file.setFilePath(request.filePath());
        file.setContent(Base64.getEncoder().encodeToString(
                request.content().getBytes(StandardCharsets.UTF_8)));
        file.setEncoding(Constants.Encoding.BASE64);
        RepositoryFileResponse result = api.getRepositoryFileApi()
                .updateFile(projectId, file, request.branchName(), request.commitMessage());
        return new RepoFileSummary(result.getFilePath(), result.getBranch(),
                request.content(), "base64", null, null);
    }
}
