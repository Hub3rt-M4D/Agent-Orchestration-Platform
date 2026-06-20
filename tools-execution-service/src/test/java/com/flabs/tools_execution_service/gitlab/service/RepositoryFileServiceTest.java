package com.flabs.tools_execution_service.gitlab.service;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.gitlab4j.api.GitLabApi;
import org.gitlab4j.api.GitLabApiException;
import org.gitlab4j.api.RepositoryFileApi;
import org.gitlab4j.api.models.RepositoryFile;
import org.gitlab4j.api.models.RepositoryFileResponse;
import org.gitlab4j.models.Constants;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.flabs.tools_execution_service.gitlab.model.CreateFileRequest;
import com.flabs.tools_execution_service.gitlab.model.RepoFileSummary;
import com.flabs.tools_execution_service.gitlab.model.UpdateFileRequest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RepositoryFileServiceTest {

    @Mock GitLabApi api;
    @Mock RepositoryFileApi repositoryFileApi;

    private final RepositoryFileService service = new RepositoryFileService();

    @BeforeEach
    void setUp() {
        when(api.getRepositoryFileApi()).thenReturn(repositoryFileApi);
    }

    @Test
    void getFile_decodesBase64ContentAndMapsEncoding() throws GitLabApiException {
        String plainContent = "print('hello')";
        String base64Content = Base64.getEncoder().encodeToString(plainContent.getBytes(StandardCharsets.UTF_8));

        RepositoryFile file = mock(RepositoryFile.class);
        when(file.getFilePath()).thenReturn("src/main.py");
        when(file.getContent()).thenReturn(base64Content);
        when(file.getEncoding()).thenReturn(Constants.Encoding.BASE64);
        when(file.getSize()).thenReturn(14);
        when(file.getLastCommitId()).thenReturn("abc123");
        when(repositoryFileApi.getFile(10L, "src/main.py", "main")).thenReturn(file);

        RepoFileSummary result = service.getFile(api, 10L, "src/main.py", "main");

        assertThat(result.filePath()).isEqualTo("src/main.py");
        assertThat(result.content()).isEqualTo(plainContent);
        assertThat(result.encoding()).isEqualTo("base64");
        assertThat(result.size()).isEqualTo(14);
        assertThat(result.lastCommitId()).isEqualTo("abc123");
    }

    @Test
    void getFile_nullContent_returnsNullContent() throws GitLabApiException {
        RepositoryFile file = mock(RepositoryFile.class);
        when(file.getFilePath()).thenReturn("README.md");
        when(file.getContent()).thenReturn(null);
        when(file.getEncoding()).thenReturn(null);
        when(file.getSize()).thenReturn(null);
        when(file.getLastCommitId()).thenReturn(null);
        when(repositoryFileApi.getFile(10L, "README.md", "main")).thenReturn(file);

        RepoFileSummary result = service.getFile(api, 10L, "README.md", "main");

        assertThat(result.content()).isNull();
        assertThat(result.encoding()).isNull();
    }

    @Test
    void createFile_encodesContentAsBase64AndReturnsResponse() throws GitLabApiException {
        RepositoryFileResponse response = mock(RepositoryFileResponse.class);
        when(response.getFilePath()).thenReturn("src/New.java");
        when(response.getBranch()).thenReturn("feature/add");
        when(repositoryFileApi.createFile(eq(10L), any(RepositoryFile.class),
                eq("feature/add"), eq("Add new file"))).thenReturn(response);

        CreateFileRequest request = new CreateFileRequest("src/New.java", "public class New {}", "Add new file", "feature/add");
        RepoFileSummary result = service.createFile(api, 10L, request);

        assertThat(result.filePath()).isEqualTo("src/New.java");
        assertThat(result.ref()).isEqualTo("feature/add");
        assertThat(result.content()).isEqualTo("public class New {}");
        assertThat(result.encoding()).isEqualTo("base64");
    }

    @Test
    void createFile_sendsBase64EncodedContentInRepositoryFile() throws GitLabApiException {
        RepositoryFileResponse response = mock(RepositoryFileResponse.class);
        when(response.getFilePath()).thenReturn("hello.txt");
        when(response.getBranch()).thenReturn("main");
        when(repositoryFileApi.createFile(eq(10L), any(RepositoryFile.class), eq("main"), eq("Init")))
                .thenReturn(response);

        service.createFile(api, 10L, new CreateFileRequest("hello.txt", "hello", "Init", "main"));

        ArgumentCaptor<RepositoryFile> captor = ArgumentCaptor.forClass(RepositoryFile.class);
        verify(repositoryFileApi).createFile(eq(10L), captor.capture(), eq("main"), eq("Init"));
        String expectedBase64 = Base64.getEncoder().encodeToString("hello".getBytes(StandardCharsets.UTF_8));
        assertThat(captor.getValue().getContent()).isEqualTo(expectedBase64);
        assertThat(captor.getValue().getEncoding()).isEqualTo(Constants.Encoding.BASE64);
    }

    @Test
    void updateFile_encodesContentAndReturnsResponse() throws GitLabApiException {
        RepositoryFileResponse response = mock(RepositoryFileResponse.class);
        when(response.getFilePath()).thenReturn("src/Existing.java");
        when(response.getBranch()).thenReturn("main");
        when(repositoryFileApi.updateFile(eq(10L), any(RepositoryFile.class),
                eq("main"), eq("Update file"))).thenReturn(response);

        UpdateFileRequest request = new UpdateFileRequest("src/Existing.java", "new content", "Update file", "main");
        RepoFileSummary result = service.updateFile(api, 10L, request);

        assertThat(result.filePath()).isEqualTo("src/Existing.java");
        assertThat(result.content()).isEqualTo("new content");
    }
}
