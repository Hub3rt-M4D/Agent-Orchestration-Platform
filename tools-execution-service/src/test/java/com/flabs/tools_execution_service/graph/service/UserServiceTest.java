package com.flabs.tools_execution_service.graph.service;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.flabs.tools_execution_service.graph.model.PresenceSummary;
import com.flabs.tools_execution_service.graph.model.UserSummary;
import com.microsoft.graph.models.Presence;
import com.microsoft.graph.models.User;
import com.microsoft.graph.models.UserCollectionResponse;
import com.microsoft.graph.serviceclient.GraphServiceClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    GraphServiceClient client;

    private final UserService service = new UserService();

    @Test
    void getMe_returnsMappedUserSummary() {
        User user = mock(User.class);
        when(user.getId()).thenReturn("user-1");
        when(user.getDisplayName()).thenReturn("Jane Doe");
        when(user.getMail()).thenReturn("jane@example.com");
        when(user.getJobTitle()).thenReturn("Engineer");
        when(user.getDepartment()).thenReturn("R&D");
        when(client.me().get(any())).thenReturn(user);

        UserSummary result = service.getMe(client);

        assertThat(result.id()).isEqualTo("user-1");
        assertThat(result.displayName()).isEqualTo("Jane Doe");
        assertThat(result.email()).isEqualTo("jane@example.com");
        assertThat(result.jobTitle()).isEqualTo("Engineer");
    }

    @Test
    void getMe_usesUserPrincipalNameWhenMailNull() {
        User user = mock(User.class);
        when(user.getId()).thenReturn("user-2");
        when(user.getDisplayName()).thenReturn("Bob");
        when(user.getMail()).thenReturn(null);
        when(user.getUserPrincipalName()).thenReturn("bob@company.com");
        when(user.getJobTitle()).thenReturn(null);
        when(user.getDepartment()).thenReturn(null);
        when(client.me().get(any())).thenReturn(user);

        UserSummary result = service.getMe(client);

        assertThat(result.email()).isEqualTo("bob@company.com");
    }

    @Test
    void searchUsers_returnsMappedList() {
        User u1 = buildUser("u1", "Alice");
        User u2 = buildUser("u2", "Alan");
        UserCollectionResponse response = mock(UserCollectionResponse.class);
        when(response.getValue()).thenReturn(List.of(u1, u2));
        when(client.users().get(any())).thenReturn(response);

        List<UserSummary> result = service.searchUsers(client, "Al");

        assertThat(result).hasSize(2);
        assertThat(result.get(0).id()).isEqualTo("u1");
        assertThat(result.get(1).id()).isEqualTo("u2");
    }

    @Test
    void searchUsers_nullResponse_returnsEmptyList() {
        when(client.users().get(any())).thenReturn(null);

        List<UserSummary> result = service.searchUsers(client, "xyz");

        assertThat(result).isEmpty();
    }

    @Test
    void getMyPresence_returnsMappedPresenceSummary() {
        Presence presence = mock(Presence.class);
        when(presence.getId()).thenReturn("user-1");
        when(presence.getAvailability()).thenReturn(null);
        when(presence.getActivity()).thenReturn(null);
        when(client.me().presence().get()).thenReturn(presence);

        PresenceSummary result = service.getMyPresence(client);

        assertThat(result.userId()).isEqualTo("user-1");
    }

    @Test
    void getMyPresence_nullPresence_returnsNull() {
        when(client.me().presence().get()).thenReturn(null);

        PresenceSummary result = service.getMyPresence(client);

        assertThat(result).isNull();
    }

    @Test
    void getPresence_returnsMappedPresenceSummary() {
        Presence presence = mock(Presence.class);
        when(presence.getId()).thenReturn("user-99");
        when(presence.getAvailability()).thenReturn(null);
        when(presence.getActivity()).thenReturn(null);
        when(client.users().byUserId("user-99").presence().get()).thenReturn(presence);

        PresenceSummary result = service.getPresence(client, "user-99");

        assertThat(result.userId()).isEqualTo("user-99");
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private User buildUser(String id, String displayName) {
        User user = mock(User.class);
        when(user.getId()).thenReturn(id);
        when(user.getDisplayName()).thenReturn(displayName);
        when(user.getMail()).thenReturn(id + "@example.com");
        when(user.getJobTitle()).thenReturn(null);
        when(user.getDepartment()).thenReturn(null);
        return user;
    }
}
