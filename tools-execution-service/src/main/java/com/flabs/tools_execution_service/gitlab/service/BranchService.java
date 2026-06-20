package com.flabs.tools_execution_service.gitlab.service;

import java.time.OffsetDateTime;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

import org.gitlab4j.api.GitLabApi;
import org.gitlab4j.api.GitLabApiException;
import org.gitlab4j.api.models.Branch;
import org.gitlab4j.api.models.Commit;
import org.springframework.stereotype.Service;

import com.flabs.tools_execution_service.gitlab.model.BranchSummary;
import com.flabs.tools_execution_service.gitlab.model.CommitSummary;
import com.flabs.tools_execution_service.gitlab.model.CreateBranchRequest;
import com.flabs.tools_execution_service.gitlab.model.DiffSummary;

@Service
public class BranchService {

    public List<BranchSummary> listBranches(GitLabApi api, Long projectId) throws GitLabApiException {
        return api.getRepositoryApi().getBranches(projectId).stream()
                .map(this::toSummary)
                .collect(Collectors.toList());
    }

    public BranchSummary getBranch(GitLabApi api, Long projectId, String branchName) throws GitLabApiException {
        return toSummary(api.getRepositoryApi().getBranch(projectId, branchName));
    }

    public BranchSummary createBranch(GitLabApi api, Long projectId, CreateBranchRequest request)
            throws GitLabApiException {
        return toSummary(api.getRepositoryApi().createBranch(projectId, request.branchName(), request.ref()));
    }

    public void deleteBranch(GitLabApi api, Long projectId, String branchName) throws GitLabApiException {
        api.getRepositoryApi().deleteBranch(projectId, branchName);
    }

    public List<CommitSummary> listCommits(GitLabApi api, Long projectId, String ref, int limit,
            String since, String until, String path, Boolean all, Boolean withStats, Boolean firstParent)
            throws GitLabApiException {
        Date sinceDate = since != null ? Date.from(OffsetDateTime.parse(since).toInstant()) : null;
        Date untilDate = until != null ? Date.from(OffsetDateTime.parse(until).toInstant()) : null;
        return api.getCommitsApi()
                .getCommits(projectId, ref, sinceDate, untilDate, path, all, withStats, firstParent)
                .stream()
                .map(this::toCommitSummary)
                .collect(Collectors.toList());
    }

    public List<DiffSummary> getCommitDiff(GitLabApi api, Long projectId, String sha) throws GitLabApiException {
        return api.getCommitsApi().getDiff(projectId, sha).stream()
                .map(d -> new DiffSummary(d.getOldPath(), d.getNewPath(), d.getDiff(),
                        d.getNewFile(), d.getDeletedFile(), d.getRenamedFile()))
                .collect(Collectors.toList());
    }

    private BranchSummary toSummary(Branch b) {
        String commitId = b.getCommit() != null ? b.getCommit().getId() : null;
        String commitMsg = b.getCommit() != null ? b.getCommit().getTitle() : null;
        String webUrl = b.getWebUrl();
        return new BranchSummary(b.getName(), Boolean.TRUE.equals(b.getProtected()),
                Boolean.TRUE.equals(b.getDefault()), commitId, commitMsg, webUrl);
    }

    private CommitSummary toCommitSummary(Commit c) {
        String createdAt = c.getCreatedAt() != null ? c.getCreatedAt().toString() : null;
        Integer additions = c.getStats() != null ? c.getStats().getAdditions() : null;
        Integer deletions = c.getStats() != null ? c.getStats().getDeletions() : null;
        Integer total = c.getStats() != null ? c.getStats().getTotal() : null;
        return new CommitSummary(c.getId(), c.getShortId(), c.getTitle(),
                c.getAuthorName(), createdAt, c.getWebUrl(), additions, deletions, total);
    }
}
