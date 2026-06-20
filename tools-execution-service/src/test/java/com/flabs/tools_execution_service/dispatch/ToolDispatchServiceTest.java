package com.flabs.tools_execution_service.dispatch;

import java.util.List;
import java.util.Map;

import org.gitlab4j.api.GitLabApi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.flabs.tools_execution_service.gitlab.config.GitLabClientConfig;
import com.flabs.tools_execution_service.gitlab.model.BranchSummary;
import com.flabs.tools_execution_service.gitlab.model.CreateBranchRequest;
import com.flabs.tools_execution_service.gitlab.model.CreateIssueRequest;
import com.flabs.tools_execution_service.gitlab.model.IssueSummary;
import com.flabs.tools_execution_service.gitlab.model.ProjectSummary;
import com.flabs.tools_execution_service.gitlab.model.RepoFileSummary;
import com.flabs.tools_execution_service.gitlab.service.BranchService;
import com.flabs.tools_execution_service.gitlab.service.IssueService;
import com.flabs.tools_execution_service.gitlab.service.ProjectService;
import com.flabs.tools_execution_service.gitlab.service.RepositoryFileService;
import com.flabs.tools_execution_service.graph.config.GraphClientConfig;
import com.flabs.tools_execution_service.graph.service.GraphHttpToolClient;
import com.flabs.tools_execution_service.graph.service.CalendarService;
import com.flabs.tools_execution_service.graph.service.DriveService;
import com.flabs.tools_execution_service.graph.service.MailService;
import com.flabs.tools_execution_service.graph.service.TeamsService;
import com.flabs.tools_execution_service.graph.service.UserService;
import com.microsoft.graph.serviceclient.GraphServiceClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ToolDispatchServiceTest {

    @Mock
    GitLabClientConfig gitLabClientConfig;
    @Mock
    ProjectService projectService;
    @Mock
    IssueService issueService;
    @Mock
    BranchService branchService;
    @Mock
    RepositoryFileService repositoryFileService;
    @Mock
    GitLabApi api;

    @Mock
    GraphClientConfig graphClientConfig;
    @Mock
    GraphServiceClient graphServiceClient;
    @Mock
    MailService mailService;
    @Mock
    CalendarService calendarService;
    @Mock
    TeamsService teamsService;
    @Mock
    DriveService driveService;
    @Mock
    UserService userService;
    @Mock
    GraphHttpToolClient graphHttpToolClient;

    ToolDispatchService service;

    @BeforeEach
    void setUp() {
        service = new ToolDispatchService(
                gitLabClientConfig, projectService, issueService, branchService, repositoryFileService,
                graphClientConfig, mailService, calendarService, teamsService, driveService, userService,
                graphHttpToolClient);
        lenient().when(gitLabClientConfig.gitLabApiFor("token")).thenReturn(api);
        lenient().when(graphClientConfig.configuredAccessToken()).thenReturn("");
        lenient().when(graphClientConfig.graphClientFor("header.payload.signature")).thenReturn(graphServiceClient);
        lenient().when(graphClientConfig.graphClientFor("env.header.payload")).thenReturn(graphServiceClient);
    }

    // ── create_repository ─────────────────────────────────────────────────────

    @Test
    void createRepository_routesToProjectService() throws Exception {
        ProjectSummary expected = new ProjectSummary(1L, "my-repo", "desc", "http://url", "main", "public", "org");
        when(projectService.createProject(eq(api), eq("my-repo"), eq("desc"), eq("public"), eq(true)))
                .thenReturn(expected);

        Object result = service.dispatch("create_repository", "token", Map.of(
                "name", "my-repo",
                "description", "desc",
                "visibility", "public",
                "initialize_with_readme", true));

        assertThat(result).isEqualTo(expected);
    }

    @Test
    void createRepository_withNullOptionals_passesNullsToService() throws Exception {
        when(projectService.createProject(any(), any(), any(), any(), any()))
                .thenReturn(new ProjectSummary(2L, "bare", null, null, null, null, null));

        service.dispatch("create_repository", "token", Map.of("name", "bare"));

        verify(projectService).createProject(api, "bare", null, null, null);
    }

    // ── create_issue ──────────────────────────────────────────────────────────

    @Test
    void createIssue_routesToIssueService_withCorrectArguments() throws Exception {
        IssueSummary expected = new IssueSummary(10L, 1L, "Bug found", null, "opened", List.of(), null, null, null,
                null);
        when(issueService.createIssue(eq(api), eq(42L), any(CreateIssueRequest.class))).thenReturn(expected);

        Object result = service.dispatch("create_issue", "token", Map.of(
                "project_id", 42,
                "title", "Bug found",
                "description", "Something broke"));

        assertThat(result).isEqualTo(expected);
    }

    @Test
    void createIssue_extractsProjectIdFromString() throws Exception {
        when(issueService.createIssue(eq(api), eq(99L), any())).thenReturn(null);

        service.dispatch("create_issue", "token", Map.of("project_id", "99", "title", "t"));

        ArgumentCaptor<Long> idCap = ArgumentCaptor.forClass(Long.class);
        verify(issueService).createIssue(eq(api), idCap.capture(), any());
        assertThat(idCap.getValue()).isEqualTo(99L);
    }

    @Test
    void createIssue_mapsCreateRequestFields() throws Exception {
        when(issueService.createIssue(any(), any(), any())).thenReturn(null);

        service.dispatch("create_issue", "token", Map.of(
                "project_id", 1,
                "title", "My issue",
                "description", "Some description",
                "labels", List.of("bug", "urgent")));

        ArgumentCaptor<CreateIssueRequest> reqCap = ArgumentCaptor.forClass(CreateIssueRequest.class);
        verify(issueService).createIssue(eq(api), eq(1L), reqCap.capture());
        assertThat(reqCap.getValue().title()).isEqualTo("My issue");
        assertThat(reqCap.getValue().description()).isEqualTo("Some description");
        assertThat(reqCap.getValue().labels()).containsExactly("bug", "urgent");
    }

    // ── create_branch ─────────────────────────────────────────────────────────

    @Test
    void createBranch_routesToBranchService_withCorrectArguments() throws Exception {
        BranchSummary expected = new BranchSummary("feature/x", false, false, "abc123", "init", "http://url");
        when(branchService.createBranch(eq(api), eq(5L), any(CreateBranchRequest.class))).thenReturn(expected);

        Object result = service.dispatch("create_branch", "token", Map.of(
                "project_id", 5,
                "name", "feature/x",
                "ref", "main"));

        assertThat(result).isEqualTo(expected);
    }

    @Test
    void createBranch_mapsNameAndRefToRequest() throws Exception {
        when(branchService.createBranch(any(), any(), any())).thenReturn(null);

        service.dispatch("create_branch", "token", Map.of(
                "project_id", 1,
                "name", "hotfix/123",
                "ref", "develop"));

        ArgumentCaptor<CreateBranchRequest> reqCap = ArgumentCaptor.forClass(CreateBranchRequest.class);
        verify(branchService).createBranch(eq(api), eq(1L), reqCap.capture());
        assertThat(reqCap.getValue().branchName()).isEqualTo("hotfix/123");
        assertThat(reqCap.getValue().ref()).isEqualTo("develop");
    }

    // ── get_file_contents ─────────────────────────────────────────────────────

    @Test
    void getFileContents_routesToRepositoryFileService() throws Exception {
        RepoFileSummary expected = new RepoFileSummary("src/Main.java", "main", "content", "utf8", 200, "abc");
        when(repositoryFileService.getFile(eq(api), eq(7L), eq("src/Main.java"), eq("main"))).thenReturn(expected);

        Object result = service.dispatch("get_file_contents", "token", Map.of(
                "project_id", 7,
                "file_path", "src/Main.java"));

        assertThat(result).isEqualTo(expected);
    }

    @Test
    void getFileContents_usesProvidedRef() throws Exception {
        when(repositoryFileService.getFile(any(), any(), any(), eq("v2.0"))).thenReturn(null);

        service.dispatch("get_file_contents", "token", Map.of(
                "project_id", 3,
                "file_path", "README.md",
                "ref", "v2.0"));

        verify(repositoryFileService).getFile(api, 3L, "README.md", "v2.0");
    }

    @Test
    void getFileContents_defaultsRefToMain_whenNotProvided() throws Exception {
        when(repositoryFileService.getFile(any(), any(), any(), eq("main"))).thenReturn(null);

        service.dispatch("get_file_contents", "token", Map.of(
                "project_id", 3,
                "file_path", "README.md"));

        verify(repositoryFileService).getFile(api, 3L, "README.md", "main");
    }

    // ── list operations ───────────────────────────────────────────────────────

    @Test
    void listProjects_routesToProjectService() throws Exception {
        when(projectService.listProjects(eq(api), eq("search"), eq(10)))
                .thenReturn(List.of());

        service.dispatch("list_projects", "token", Map.of("search", "search", "limit", 10));

        verify(projectService).listProjects(api, "search", 10);
    }

    @Test
    void listIssues_routesToIssueService() throws Exception {
        when(issueService.listIssues(eq(api), eq(1L), eq("opened"), eq(20)))
                .thenReturn(List.of());

        service.dispatch("list_issues", "token", Map.of("project_id", 1, "state", "opened"));

        verify(issueService).listIssues(api, 1L, "opened", 20);
    }

    @Test
    void listBranches_routesToBranchService() throws Exception {
        when(branchService.listBranches(eq(api), eq(4L))).thenReturn(List.of());

        service.dispatch("list_branches", "token", Map.of("project_id", 4));

        verify(branchService).listBranches(api, 4L);
    }

    @Test
    void listEmails_withValidHeaderToken_routesToMailService() throws Exception {
        when(mailService.listMessages(eq(graphServiceClient), eq(20), eq(null))).thenReturn(List.of());

        Object result = service.dispatch("list_emails", "header.payload.signature", Map.of());

        assertThat(result).isEqualTo(List.of());
        verify(mailService).listMessages(graphServiceClient, 20, null);
    }

    @Test
    void listEmails_withConfiguredGraphToken_routesToMailService() throws Exception {
        when(graphClientConfig.configuredAccessToken()).thenReturn("env.header.payload");
        when(mailService.listMessages(eq(graphServiceClient), eq(5), eq(null))).thenReturn(List.of());

        Object result = service.dispatch("list_emails", "", Map.of("top", 5));

        assertThat(result).isEqualTo(List.of());
        verify(mailService).listMessages(graphServiceClient, 5, null);
    }

    @Test
    void listEmails_withoutValidGraphToken_failsBeforeCallingGraph() {
        assertThatThrownBy(() -> service.dispatch("list_emails", "", Map.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Microsoft Graph access token is missing");
    }

    @Test
    void listEmails_withOpaqueGraphExplorerToken_routesToHttpClient() throws Exception {
        when(graphHttpToolClient.dispatch("list_emails", "opaque-graph-explorer-token", Map.of()))
                .thenReturn(List.of());

        Object result = service.dispatch("list_emails", "opaque-graph-explorer-token", Map.of());

        assertThat(result).isEqualTo(List.of());
        verify(graphHttpToolClient).dispatch("list_emails", "opaque-graph-explorer-token", Map.of());
    }

    @Test
    void listEmails_normalizesCopiedGraphToken() throws Exception {
        when(graphHttpToolClient.dispatch("list_emails", "copied-token", Map.of()))
                .thenReturn(List.of());

        Object result = service.dispatch("list_emails", " \"Bearer copied-token<\" ", Map.of());

        assertThat(result).isEqualTo(List.of());
        verify(graphHttpToolClient).dispatch("list_emails", "copied-token", Map.of());
    }

    // ── unknown tool ──────────────────────────────────────────────────────────

    @Test
    void unknownTool_throwsIllegalArgumentException() {
        assertThatThrownBy(() -> service.dispatch("unknown_tool", "token", Map.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unknown tool: unknown_tool");
    }
}
