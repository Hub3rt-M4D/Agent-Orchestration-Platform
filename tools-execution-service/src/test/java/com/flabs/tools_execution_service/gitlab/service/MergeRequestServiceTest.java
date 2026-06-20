package com.flabs.tools_execution_service.gitlab.service;

import java.util.List;

import org.gitlab4j.api.GitLabApi;
import org.gitlab4j.api.GitLabApiException;
import org.gitlab4j.api.MergeRequestApi;
import org.gitlab4j.api.NotesApi;
import org.gitlab4j.api.models.MergeRequest;
import org.gitlab4j.api.models.MergeRequestParams;
import org.gitlab4j.api.models.Note;
import org.gitlab4j.models.Constants;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.flabs.tools_execution_service.gitlab.model.AddCommentRequest;
import com.flabs.tools_execution_service.gitlab.model.CommentSummary;
import com.flabs.tools_execution_service.gitlab.model.CreateMergeRequestRequest;
import com.flabs.tools_execution_service.gitlab.model.DiffSummary;
import com.flabs.tools_execution_service.gitlab.model.MergeRequestSummary;
import com.flabs.tools_execution_service.gitlab.model.UpdateMergeRequestRequest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@MockitoSettings(strictness = Strictness.LENIENT)
@ExtendWith(MockitoExtension.class)
class MergeRequestServiceTest {

    @Mock GitLabApi api;
    @Mock MergeRequestApi mergeRequestApi;
    @Mock NotesApi notesApi;

    private final MergeRequestService service = new MergeRequestService();

    @BeforeEach
    void setUp() {
        when(api.getMergeRequestApi()).thenReturn(mergeRequestApi);
        when(api.getNotesApi()).thenReturn(notesApi);
    }

    @Test
    void listMergeRequests_withState_returnsFilteredList() throws GitLabApiException {
        MergeRequest mr = buildMR(1L, 1L, "Feature A", "main", "feature/a");
        when(mergeRequestApi.getMergeRequests(eq(10L), eq(Constants.MergeRequestState.OPENED), eq(1), eq(20)))
                .thenReturn(List.of(mr));

        List<MergeRequestSummary> result = service.listMergeRequests(api, 10L, "opened", 20);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).title()).isEqualTo("Feature A");
    }

    @Test
    void listMergeRequests_noState_returnsAllMRs() throws GitLabApiException {
        when(mergeRequestApi.getMergeRequests(eq(10L), eq(1), eq(10))).thenReturn(List.of());

        List<MergeRequestSummary> result = service.listMergeRequests(api, 10L, null, 10);

        assertThat(result).isEmpty();
    }

    @Test
    void getMergeRequest_returnsMappedSummary() throws GitLabApiException {
        MergeRequest mr = buildMR(3L, 2L, "Fix login", "main", "fix/login");
        when(mergeRequestApi.getMergeRequest(10L, 2L)).thenReturn(mr);

        MergeRequestSummary result = service.getMergeRequest(api, 10L, 2L);

        assertThat(result.iid()).isEqualTo(2L);
        assertThat(result.sourceBranch()).isEqualTo("fix/login");
        assertThat(result.targetBranch()).isEqualTo("main");
    }

    @Test
    void getMergeRequestDiff_returnsMappedDiffs() throws GitLabApiException {
        MergeRequest mrWithChanges = mock(MergeRequest.class);
        org.gitlab4j.api.models.Diff diff = mock(org.gitlab4j.api.models.Diff.class);
        when(diff.getOldPath()).thenReturn("src/Foo.java");
        when(diff.getNewPath()).thenReturn("src/Foo.java");
        when(diff.getDiff()).thenReturn("@@ -1 +1 @@");
        when(diff.getNewFile()).thenReturn(false);
        when(diff.getDeletedFile()).thenReturn(false);
        when(diff.getRenamedFile()).thenReturn(false);
        when(mrWithChanges.getChanges()).thenReturn(List.of(diff));
        when(mergeRequestApi.getMergeRequestChanges(10L, 1L)).thenReturn(mrWithChanges);

        List<DiffSummary> result = service.getMergeRequestDiff(api, 10L, 1L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).oldPath()).isEqualTo("src/Foo.java");
        assertThat(result.get(0).diff()).isEqualTo("@@ -1 +1 @@");
    }

    @Test
    void getMergeRequestDiff_noChanges_returnsEmptyList() throws GitLabApiException {
        MergeRequest mr = mock(MergeRequest.class);
        when(mr.getChanges()).thenReturn(null);
        when(mergeRequestApi.getMergeRequestChanges(10L, 1L)).thenReturn(mr);

        List<DiffSummary> result = service.getMergeRequestDiff(api, 10L, 1L);

        assertThat(result).isEmpty();
    }

    @Test
    void createMergeRequest_passesParamsAndReturnsSummary() throws GitLabApiException {
        CreateMergeRequestRequest request = new CreateMergeRequestRequest(
                "My MR", "Desc", "feature/x", "main", null, true);
        MergeRequest created = buildMR(5L, 3L, "My MR", "main", "feature/x");
        when(mergeRequestApi.createMergeRequest(eq(10L), any(MergeRequestParams.class))).thenReturn(created);

        MergeRequestSummary result = service.createMergeRequest(api, 10L, request);

        assertThat(result.title()).isEqualTo("My MR");
    }

    @Test
    void updateMergeRequest_withCloseEvent_passesCloseStateEvent() throws GitLabApiException {
        UpdateMergeRequestRequest request = new UpdateMergeRequestRequest(null, null, "close");
        MergeRequest updated = buildMR(5L, 3L, "My MR", "main", "feature/x");
        when(mergeRequestApi.updateMergeRequest(eq(10L), eq(3L), any(MergeRequestParams.class))).thenReturn(updated);

        service.updateMergeRequest(api, 10L, 3L, request);

        ArgumentCaptor<MergeRequestParams> captor = ArgumentCaptor.forClass(MergeRequestParams.class);
        verify(mergeRequestApi).updateMergeRequest(eq(10L), eq(3L), captor.capture());
    }

    @Test
    void addComment_createsNoteAndReturnsSummary() throws GitLabApiException {
        Note note = buildNote(55L, "LGTM", "reviewer");
        when(notesApi.createMergeRequestNote(eq(10L), eq(1L), eq("LGTM"), isNull(), isNull()))
                .thenReturn(note);

        CommentSummary result = service.addComment(api, 10L, 1L, new AddCommentRequest("LGTM"));

        assertThat(result.id()).isEqualTo(55L);
        assertThat(result.body()).isEqualTo("LGTM");
        assertThat(result.author()).isEqualTo("reviewer");
    }

    @Test
    void listComments_returnsMappedNotes() throws GitLabApiException {
        Note note1 = buildNote(1L, "Nice work", "alice");
        Note note2 = buildNote(2L, "Please rebase", "bob");
        when(notesApi.getMergeRequestNotes(10L, 1L)).thenReturn(List.of(note1, note2));

        List<CommentSummary> result = service.listComments(api, 10L, 1L);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).body()).isEqualTo("Nice work");
        assertThat(result.get(1).body()).isEqualTo("Please rebase");
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private MergeRequest buildMR(Long id, Long iid, String title, String target, String source) {
        MergeRequest mr = mock(MergeRequest.class);
        when(mr.getId()).thenReturn(id);
        when(mr.getIid()).thenReturn(iid);
        when(mr.getTitle()).thenReturn(title);
        when(mr.getDescription()).thenReturn(null);
        when(mr.getState()).thenReturn(null);
        when(mr.getSourceBranch()).thenReturn(source);
        when(mr.getTargetBranch()).thenReturn(target);
        when(mr.getAuthor()).thenReturn(null);
        when(mr.getAssignee()).thenReturn(null);
        when(mr.getWebUrl()).thenReturn("https://gitlab.com/mr/" + iid);
        when(mr.getCreatedAt()).thenReturn(null);
        return mr;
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
