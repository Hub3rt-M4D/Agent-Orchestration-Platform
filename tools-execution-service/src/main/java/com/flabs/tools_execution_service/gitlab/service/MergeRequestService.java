package com.flabs.tools_execution_service.gitlab.service;

import java.util.List;
import java.util.stream.Collectors;

import org.gitlab4j.models.Constants;
import org.gitlab4j.api.GitLabApi;
import org.gitlab4j.api.GitLabApiException;
import org.gitlab4j.api.models.MergeRequest;
import org.gitlab4j.api.models.MergeRequestParams;
import org.gitlab4j.api.models.Note;
import org.springframework.stereotype.Service;

import com.flabs.tools_execution_service.gitlab.model.AddCommentRequest;
import com.flabs.tools_execution_service.gitlab.model.CommentSummary;
import com.flabs.tools_execution_service.gitlab.model.CreateMergeRequestRequest;
import com.flabs.tools_execution_service.gitlab.model.DiffSummary;
import com.flabs.tools_execution_service.gitlab.model.MergeRequestSummary;
import com.flabs.tools_execution_service.gitlab.model.UpdateMergeRequestRequest;

@Service
public class MergeRequestService {

    public List<MergeRequestSummary> listMergeRequests(GitLabApi api, Long projectId, String state, int limit)
            throws GitLabApiException {
        List<MergeRequest> mrs;
        if (state != null && !state.isBlank()) {
            Constants.MergeRequestState mrState = Constants.MergeRequestState.valueOf(state.toUpperCase());
            mrs = api.getMergeRequestApi().getMergeRequests(projectId, mrState, 1, limit);
        } else {
            mrs = api.getMergeRequestApi().getMergeRequests(projectId, 1, limit);
        }
        return mrs.stream().map(this::toSummary).collect(Collectors.toList());
    }

    public MergeRequestSummary getMergeRequest(GitLabApi api, Long projectId, Long mrIid)
            throws GitLabApiException {
        return toSummary(api.getMergeRequestApi().getMergeRequest(projectId, mrIid));
    }

    public List<DiffSummary> getMergeRequestDiff(GitLabApi api, Long projectId, Long mrIid)
            throws GitLabApiException {
        MergeRequest mrWithChanges = api.getMergeRequestApi().getMergeRequestChanges(projectId, mrIid);
        if (mrWithChanges.getChanges() == null) return List.of();
        return mrWithChanges.getChanges().stream()
                .map(d -> new DiffSummary(d.getOldPath(), d.getNewPath(), d.getDiff(),
                        d.getNewFile(), d.getDeletedFile(), d.getRenamedFile()))
                .collect(Collectors.toList());
    }

    public MergeRequestSummary createMergeRequest(GitLabApi api, Long projectId, CreateMergeRequestRequest request)
            throws GitLabApiException {
        MergeRequestParams params = new MergeRequestParams()
                .withTitle(request.title())
                .withDescription(request.description())
                .withSourceBranch(request.sourceBranch())
                .withTargetBranch(request.targetBranch())
                .withAssigneeId(request.assigneeId())
                .withRemoveSourceBranch(request.removeSourceBranch());
        return toSummary(api.getMergeRequestApi().createMergeRequest(projectId, params));
    }

    public MergeRequestSummary updateMergeRequest(GitLabApi api, Long projectId, Long mrIid,
            UpdateMergeRequestRequest request) throws GitLabApiException {
        MergeRequestParams params = new MergeRequestParams();
        if (request.title() != null) params.withTitle(request.title());
        if (request.description() != null) params.withDescription(request.description());
        if (request.stateEvent() != null) {
            params.withStateEvent(Constants.StateEvent.valueOf(request.stateEvent().toUpperCase()));
        }
        return toSummary(api.getMergeRequestApi().updateMergeRequest(projectId, mrIid, params));
    }

    public MergeRequestSummary mergeMergeRequest(GitLabApi api, Long projectId, Long mrIid)
            throws GitLabApiException {
        return toSummary(api.getMergeRequestApi().acceptMergeRequest(projectId, mrIid));
    }

    public CommentSummary addComment(GitLabApi api, Long projectId, Long mrIid, AddCommentRequest request)
            throws GitLabApiException {
        Note note = api.getNotesApi().createMergeRequestNote(projectId, mrIid, request.body(), null, null);
        String author = note.getAuthor() != null ? note.getAuthor().getUsername() : null;
        String createdAt = note.getCreatedAt() != null ? note.getCreatedAt().toString() : null;
        return new CommentSummary(note.getId(), note.getBody(), author, createdAt);
    }

    public List<CommentSummary> listComments(GitLabApi api, Long projectId, Long mrIid)
            throws GitLabApiException {
        return api.getNotesApi().getMergeRequestNotes(projectId, mrIid).stream()
                .map(n -> {
                    String author = n.getAuthor() != null ? n.getAuthor().getUsername() : null;
                    String createdAt = n.getCreatedAt() != null ? n.getCreatedAt().toString() : null;
                    return new CommentSummary(n.getId(), n.getBody(), author, createdAt);
                })
                .collect(Collectors.toList());
    }

    private MergeRequestSummary toSummary(MergeRequest mr) {
        String author = mr.getAuthor() != null ? mr.getAuthor().getUsername() : null;
        String assignee = mr.getAssignee() != null ? mr.getAssignee().getUsername() : null;
        String state = mr.getState() != null ? mr.getState().toString() : null;
        String createdAt = mr.getCreatedAt() != null ? mr.getCreatedAt().toString() : null;
        return new MergeRequestSummary(mr.getId(), mr.getIid(), mr.getTitle(), mr.getDescription(),
                state, mr.getSourceBranch(), mr.getTargetBranch(), author, assignee, mr.getWebUrl(), createdAt);
    }
}
