package com.flabs.tools_execution_service.gitlab.service;

import java.util.List;
import java.util.stream.Collectors;

import org.gitlab4j.models.Constants;
import org.gitlab4j.api.GitLabApi;
import org.gitlab4j.api.GitLabApiException;
import org.gitlab4j.api.models.Issue;
import org.gitlab4j.api.models.IssueFilter;
import org.gitlab4j.api.models.Note;
import org.springframework.stereotype.Service;

import com.flabs.tools_execution_service.gitlab.model.AddCommentRequest;
import com.flabs.tools_execution_service.gitlab.model.CommentSummary;
import com.flabs.tools_execution_service.gitlab.model.CreateIssueRequest;
import com.flabs.tools_execution_service.gitlab.model.IssueSummary;
import com.flabs.tools_execution_service.gitlab.model.UpdateIssueRequest;

@Service
public class IssueService {

    public List<IssueSummary> listIssues(GitLabApi api, Long projectId, String state, int limit)
            throws GitLabApiException {
        IssueFilter filter = new IssueFilter();
        if (state != null && !state.isBlank()) {
            filter.setState(Constants.IssueState.valueOf(state.toUpperCase()));
        }
        List<Issue> issues = api.getIssuesApi().getIssues(projectId, filter, 1, limit);
        return issues.stream().map(this::toSummary).collect(Collectors.toList());
    }

    public IssueSummary getIssue(GitLabApi api, Long projectId, Long issueIid) throws GitLabApiException {
        return toSummary(api.getIssuesApi().getIssue(projectId, issueIid));
    }

    public IssueSummary createIssue(GitLabApi api, Long projectId, CreateIssueRequest request)
            throws GitLabApiException {
        String labels = request.labels() != null && !request.labels().isEmpty()
                ? String.join(",", request.labels())
                : null;
        return toSummary(api.getIssuesApi().createIssue(
                projectId, request.title(), request.description(),
                null, request.assigneeIds(), null, labels, null, null, null, null));
    }

    public IssueSummary updateIssue(GitLabApi api, Long projectId, Long issueIid, UpdateIssueRequest request)
            throws GitLabApiException {
        Constants.StateEvent stateEvent = null;
        if (request.stateEvent() != null) {
            stateEvent = Constants.StateEvent.valueOf(request.stateEvent().toUpperCase());
        }
        String labels = request.labels() != null ? String.join(",", request.labels()) : null;
        return toSummary(api.getIssuesApi().updateIssue(
                projectId, issueIid, request.title(), request.description(),
                null, request.assigneeIds(), null, labels, stateEvent, null, null));
    }

    public CommentSummary addComment(GitLabApi api, Long projectId, Long issueIid, AddCommentRequest request)
            throws GitLabApiException {
        Note note = api.getNotesApi().createIssueNote(projectId, issueIid, request.body());
        return toCommentSummary(note);
    }

    public List<CommentSummary> listComments(GitLabApi api, Long projectId, Long issueIid)
            throws GitLabApiException {
        return api.getNotesApi().getIssueNotes(projectId, issueIid).stream()
                .map(this::toCommentSummary)
                .collect(Collectors.toList());
    }

    private IssueSummary toSummary(Issue i) {
        String assignee = i.getAssignee() != null ? i.getAssignee().getUsername() : null;
        String author = i.getAuthor() != null ? i.getAuthor().getUsername() : null;
        String state = i.getState() != null ? i.getState().toString() : null;
        String createdAt = i.getCreatedAt() != null ? i.getCreatedAt().toString() : null;
        return new IssueSummary(i.getId(), i.getIid(), i.getTitle(), i.getDescription(),
                state, i.getLabels(), assignee, author, i.getWebUrl(), createdAt);
    }

    private CommentSummary toCommentSummary(Note n) {
        String author = n.getAuthor() != null ? n.getAuthor().getUsername() : null;
        String createdAt = n.getCreatedAt() != null ? n.getCreatedAt().toString() : null;
        return new CommentSummary(n.getId(), n.getBody(), author, createdAt);
    }
}
