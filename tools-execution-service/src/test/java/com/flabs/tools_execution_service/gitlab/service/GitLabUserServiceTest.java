package com.flabs.tools_execution_service.gitlab.service;

import java.util.List;

import org.gitlab4j.api.GitLabApi;
import org.gitlab4j.api.GitLabApiException;
import org.gitlab4j.api.UserApi;
import org.gitlab4j.api.models.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.flabs.tools_execution_service.gitlab.model.GitLabUserSummary;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GitLabUserServiceTest {

    @Mock GitLabApi api;
    @Mock UserApi userApi;

    private final GitLabUserService service = new GitLabUserService();

    @BeforeEach
    void setUp() {
        when(api.getUserApi()).thenReturn(userApi);
    }

    @Test
    void getCurrentUser_returnsMappedSummary() throws GitLabApiException {
        User user = buildUser(1L, "johndoe", "John Doe");
        when(userApi.getCurrentUser()).thenReturn(user);

        GitLabUserSummary result = service.getCurrentUser(api);

        assertThat(result.id()).isEqualTo(1L);
        assertThat(result.username()).isEqualTo("johndoe");
        assertThat(result.name()).isEqualTo("John Doe");
        assertThat(result.email()).isEqualTo("johndoe@example.com");
    }

    @Test
    void searchUsers_returnsMappedUserList() throws GitLabApiException {
        User u1 = buildUser(1L, "alice", "Alice Smith");
        User u2 = buildUser(2L, "bob", "Bob Jones");
        when(userApi.findUsers("alice")).thenReturn(List.of(u1, u2));

        List<GitLabUserSummary> result = service.searchUsers(api, "alice");

        assertThat(result).hasSize(2);
        assertThat(result.get(0).username()).isEqualTo("alice");
        assertThat(result.get(1).username()).isEqualTo("bob");
    }

    @Test
    void searchUsers_noResults_returnsEmptyList() throws GitLabApiException {
        when(userApi.findUsers("unknown")).thenReturn(List.of());

        List<GitLabUserSummary> result = service.searchUsers(api, "unknown");

        assertThat(result).isEmpty();
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private User buildUser(Long id, String username, String name) {
        User user = mock(User.class);
        when(user.getId()).thenReturn(id);
        when(user.getUsername()).thenReturn(username);
        when(user.getName()).thenReturn(name);
        when(user.getEmail()).thenReturn(username + "@example.com");
        when(user.getWebUrl()).thenReturn("https://gitlab.com/" + username);
        when(user.getAvatarUrl()).thenReturn("https://gitlab.com/avatars/" + username);
        return user;
    }
}
