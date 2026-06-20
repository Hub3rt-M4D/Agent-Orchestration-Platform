package com.flabs.tools_execution_service.gitlab.service;

import java.util.List;

import org.gitlab4j.api.GitLabApi;
import org.gitlab4j.api.GitLabApiException;
import org.gitlab4j.api.IssuesApi;
import org.gitlab4j.api.NotesApi;
import org.gitlab4j.api.models.Issue;
import org.gitlab4j.api.models.IssueFilter;
import org.gitlab4j.api.models.Note;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.flabs.tools_execution_service.gitlab.model.AddCommentRequest;
import com.flabs.tools_execution_service.gitlab.model.CommentSummary;
import com.flabs.tools_execution_service.gitlab.model.CreateIssueRequest;
import com.flabs.tools_execution_service.gitlab.model.IssueSummary;
import com.flabs.tools_execution_service.gitlab.model.UpdateIssueRequest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@MockitoSettings(strictness = Strictness.LENIENT)
@ExtendWith(MockitoExtension.class)
class IssueServiceTest {

    @Mock GitLabApi api;
    @Mock IssuesApi issuesApi;
    @Mock NotesApi notesApi;

    private final IssueService service = new IssueService();

    @BeforeEach
    void setUp() {
        when(api.getIssuesApi()).thenReturn(issuesApi);
        when(api.getNotesApi()).thenReturn(notesApi);
    }

    @Test
    void listIssues_withStateFilter_appliesFilterAndReturnsMappedList() throws GitLabApiException {
        Issue issue = buildIssue(1L, 1L, "Bug fix", "opened");
        when(issuesApi.getIssues(eq(10L), any(IssueFilter.class), eq(1), eq(20))).thenReturn(List.of(issue));

        List<IssueSummary> result = service.listIssues(api, 10L, "opened", 20);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).title()).isEqualTo("Bug fix");
        assertThat(result.get(0).id()).isEqualTo(1L);
    }

    @Test
    void listIssues_noState_passesFilterWithNoState() throws GitLabApiException {
        when(issuesApi.getIssues(eq(10L), any(IssueFilter.class), eq(1), eq(10))).thenReturn(List.of());

        List<IssueSummary> result = service.listIssues(api, 10L, null, 10);

        assertThat(result).isEmpty();
    }

    @Test
    void getIssue_returnsMappedSummary() throws GitLabApiException {
        Issue issue = buildIssue(5L, 2L, "Feature request", "opened");
        when(issuesApi.getIssue(10L, 2L)).thenReturn(issue);

        IssueSummary result = service.getIssue(api, 10L, 2L);

        assertThat(result.iid()).isEqualTo(2L);
        assertThat(result.title()).isEqualTo("Feature request");
    }

    @Test
    void createIssue_withLabelsAndAssignees_callsApiWithCorrectParams() throws GitLabApiException {
        CreateIssueRequest request = new CreateIssueRequest("New Issue", "Desc", List.of("bug", "p1"), List.of(42L));
        Issue created = buildIssue(7L, 3L, "New Issue", "opened");
        when(issuesApi.createIssue(eq(10L), eq("New Issue"), eq("Desc"), isNull(), eq(List.of(42L)),
                isNull(), eq("bug,p1"), isNull(), isNull(), isNull(), isNull())).thenReturn(created);

        IssueSummary result = service.createIssue(api, 10L, request);

        assertThat(result.title()).isEqualTo("New Issue");
        assertThat(result.id()).isEqualTo(7L);
    }

    @Test
    void createIssue_noLabels_passesNullLabels() throws GitLabApiException {
        CreateIssueRequest request = new CreateIssueRequest("Simple Issue", null, null, null);
        Issue created = buildIssue(8L, 4L, "Simple Issue", "opened");
        when(issuesApi.createIssue(eq(10L), eq("Simple Issue"), isNull(), isNull(), isNull(),
                isNull(), isNull(), isNull(), isNull(), isNull(), isNull())).thenReturn(created);

        service.createIssue(api, 10L, request);

        verify(issuesApi).createIssue(eq(10L), eq("Simple Issue"), isNull(), isNull(), isNull(),
                isNull(), isNull(), isNull(), isNull(), isNull(), isNull());
    }

    @Test
    void updateIssue_withCloseStateEvent_passesClosedStateEvent() throws GitLabApiException {
        UpdateIssueRequest request = new UpdateIssueRequest(null, null, null, null, "close");
        Issue updated = buildIssue(5L, 2L, "Bug fix", "closed");
        when(issuesApi.updateIssue(eq(10L), eq(2L), isNull(), isNull(), isNull(), isNull(),
                isNull(), isNull(), eq(org.gitlab4j.models.Constants.StateEvent.CLOSE), isNull(), isNull()))
                .thenReturn(updated);

        IssueSummary result = service.updateIssue(api, 10L, 2L, request);

        assertThat(result.id()).isEqualTo(5L);
    }

    @Test
    void addComment_createsNoteAndReturnsSummary() throws GitLabApiException {
        Note note = buildNote(99L, "Looks good!", "reviewer");
        when(notesApi.createIssueNote(10L, 2L, "Looks good!")).thenReturn(note);

        CommentSummary result = service.addComment(api, 10L, 2L, new AddCommentRequest("Looks good!"));

        assertThat(result.id()).isEqualTo(99L);
        assertThat(result.body()).isEqualTo("Looks good!");
        assertThat(result.author()).isEqualTo("reviewer");
    }

    @Test
    void listComments_returnsAllNotesMapped() throws GitLabApiException {
        Note n1 = buildNote(1L, "First comment", "alice");
        Note n2 = buildNote(2L, "Second comment", "bob");
        when(notesApi.getIssueNotes(10L, 2L)).thenReturn(List.of(n1, n2));

        List<CommentSummary> result = service.listComments(api, 10L, 2L);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).author()).isEqualTo("alice");
        assertThat(result.get(1).author()).isEqualTo("bob");
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private Issue buildIssue(Long id, Long iid, String title, String state) {
        Issue issue = mock(Issue.class);
        when(issue.getId()).thenReturn(id);
        when(issue.getIid()).thenReturn(iid);
        when(issue.getTitle()).thenReturn(title);
        when(issue.getDescription()).thenReturn(null);
        when(issue.getState()).thenReturn(
                state != null ? org.gitlab4j.models.Constants.IssueState.valueOf(state.toUpperCase()) : null);
        when(issue.getLabels()).thenReturn(List.of());
        when(issue.getAssignee()).thenReturn(null);
        when(issue.getAuthor()).thenReturn(null);
        when(issue.getWebUrl()).thenReturn("https://gitlab.com/issues/" + iid);
        when(issue.getCreatedAt()).thenReturn(null);
        return issue;
    }

    private Note buildNote(Long id, String body, String authorUsername) {
        Note note = mock(Note.class);
        when(note.getId()).thenReturn(id);
        when(note.getBody()).thenReturn(body);
        org.gitlab4j.api.models.Author author = mock(org.gitlab4j.api.models.Author.class);
        when(author.getUsername()).thenReturn(authorUsername);
        when(note.getAuthor()).thenReturn(author);
        when(note.getCreatedAt()).thenReturn(null);
        return note;
    }
}
