package com.flabs.tools_execution_service.gitlab.service;

import java.util.List;

import org.gitlab4j.api.CommitsApi;
import org.gitlab4j.api.GitLabApi;
import org.gitlab4j.api.GitLabApiException;
import org.gitlab4j.api.RepositoryApi;
import org.gitlab4j.api.models.Branch;
import org.gitlab4j.api.models.Commit;
import org.gitlab4j.api.models.CommitStats;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.flabs.tools_execution_service.gitlab.model.BranchSummary;
import com.flabs.tools_execution_service.gitlab.model.CommitSummary;
import com.flabs.tools_execution_service.gitlab.model.CreateBranchRequest;
import com.flabs.tools_execution_service.gitlab.model.DiffSummary;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@MockitoSettings(strictness = Strictness.LENIENT)
@ExtendWith(MockitoExtension.class)
class BranchServiceTest {

    @Mock GitLabApi api;
    @Mock RepositoryApi repositoryApi;
    @Mock CommitsApi commitsApi;

    private final BranchService service = new BranchService();

    @BeforeEach
    void setUp() {
        when(api.getRepositoryApi()).thenReturn(repositoryApi);
        when(api.getCommitsApi()).thenReturn(commitsApi);
    }

    @Test
    void listBranches_returnsMappedBranchList() throws GitLabApiException {
        Branch branch = buildBranch("main", true, true);
        when(repositoryApi.getBranches(10L)).thenReturn(List.of(branch));

        List<BranchSummary> result = service.listBranches(api, 10L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).name()).isEqualTo("main");
        assertThat(result.get(0).isDefault()).isTrue();
        assertThat(result.get(0).isProtected()).isTrue();
    }

    @Test
    void getBranch_returnsMappedBranchSummary() throws GitLabApiException {
        Branch branch = buildBranch("feature/x", false, false);
        when(repositoryApi.getBranch(10L, "feature/x")).thenReturn(branch);

        BranchSummary result = service.getBranch(api, 10L, "feature/x");

        assertThat(result.name()).isEqualTo("feature/x");
        assertThat(result.isProtected()).isFalse();
    }

    @Test
    void createBranch_callsApiAndReturnsSummary() throws GitLabApiException {
        Branch branch = buildBranch("release/1.0", false, false);
        when(repositoryApi.createBranch(10L, "release/1.0", "main")).thenReturn(branch);

        BranchSummary result = service.createBranch(api, 10L, new CreateBranchRequest("release/1.0", "main"));

        assertThat(result.name()).isEqualTo("release/1.0");
        verify(repositoryApi).createBranch(10L, "release/1.0", "main");
    }

    @Test
    void deleteBranch_callsDeleteApi() throws GitLabApiException {
        service.deleteBranch(api, 10L, "feature/old");

        verify(repositoryApi).deleteBranch(10L, "feature/old");
    }

    @Test
    void listCommits_withAllNullOptions_returnsCommitList() throws GitLabApiException {
        Commit commit = buildCommit("abc123", "Fix bug", "Alice", null);
        when(commitsApi.getCommits(eq(10L), eq("main"), isNull(), isNull(), isNull(), isNull(), isNull(), isNull()))
                .thenReturn(List.of(commit));

        List<CommitSummary> result = service.listCommits(api, 10L, "main", 20,
                null, null, null, null, null, null);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).shortId()).isEqualTo("abc123");
        assertThat(result.get(0).authorName()).isEqualTo("Alice");
        assertThat(result.get(0).statsAdditions()).isNull();
    }

    @Test
    void listCommits_withStats_populatesStatsFields() throws GitLabApiException {
        CommitStats stats = mock(CommitStats.class);
        when(stats.getAdditions()).thenReturn(10);
        when(stats.getDeletions()).thenReturn(3);
        when(stats.getTotal()).thenReturn(13);
        Commit commit = buildCommit("def456", "Add feature", "Bob", stats);
        when(commitsApi.getCommits(eq(10L), eq("main"), isNull(), isNull(), isNull(), eq(Boolean.FALSE), eq(Boolean.TRUE), isNull()))
                .thenReturn(List.of(commit));

        List<CommitSummary> result = service.listCommits(api, 10L, "main", 20,
                null, null, null, false, true, null);

        assertThat(result.get(0).statsAdditions()).isEqualTo(10);
        assertThat(result.get(0).statsDeletions()).isEqualTo(3);
        assertThat(result.get(0).statsTotal()).isEqualTo(13);
    }

    @Test
    void getCommitDiff_returnsMappedDiffs() throws GitLabApiException {
        org.gitlab4j.api.models.Diff diff = mock(org.gitlab4j.api.models.Diff.class);
        when(diff.getOldPath()).thenReturn("src/Main.java");
        when(diff.getNewPath()).thenReturn("src/Main.java");
        when(diff.getDiff()).thenReturn("+line");
        when(diff.getNewFile()).thenReturn(false);
        when(diff.getDeletedFile()).thenReturn(false);
        when(diff.getRenamedFile()).thenReturn(false);
        when(commitsApi.getDiff(10L, "abc123")).thenReturn(List.of(diff));

        List<DiffSummary> result = service.getCommitDiff(api, 10L, "abc123");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).newPath()).isEqualTo("src/Main.java");
        assertThat(result.get(0).diff()).isEqualTo("+line");
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private Branch buildBranch(String name, boolean isProtected, boolean isDefault) {
        Branch branch = mock(Branch.class);
        when(branch.getName()).thenReturn(name);
        when(branch.getProtected()).thenReturn(isProtected);
        when(branch.getDefault()).thenReturn(isDefault);
        Commit commit = mock(Commit.class);
        when(commit.getId()).thenReturn("commitId");
        when(commit.getTitle()).thenReturn("commit message");
        when(branch.getCommit()).thenReturn(commit);
        when(branch.getWebUrl()).thenReturn("https://gitlab.com/branches/" + name);
        return branch;
    }

    private Commit buildCommit(String shortId, String title, String author, CommitStats stats) {
        Commit commit = mock(Commit.class);
        when(commit.getId()).thenReturn(shortId + "fullhash");
        when(commit.getShortId()).thenReturn(shortId);
        when(commit.getTitle()).thenReturn(title);
        when(commit.getAuthorName()).thenReturn(author);
        when(commit.getCreatedAt()).thenReturn(null);
        when(commit.getWebUrl()).thenReturn("https://gitlab.com/commits/" + shortId);
        when(commit.getStats()).thenReturn(stats);
        return commit;
    }
}
