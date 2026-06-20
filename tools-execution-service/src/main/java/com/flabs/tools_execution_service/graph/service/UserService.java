package com.flabs.tools_execution_service.graph.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.flabs.tools_execution_service.graph.model.PresenceSummary;
import com.flabs.tools_execution_service.graph.model.UserSummary;
import com.microsoft.graph.models.User;
import com.microsoft.graph.serviceclient.GraphServiceClient;

@Service
public class UserService {


    public UserSummary getMe(GraphServiceClient client) {
        var user = client.me().get(config ->
            config.queryParameters.select = new String[]{"id", "displayName", "mail", "userPrincipalName", "jobTitle", "department"}
        );
        return toSummary(user);
    }

    public List<UserSummary> searchUsers(GraphServiceClient client, String query) {
        var response = client.users().get(config -> {
            config.queryParameters.search = "\"displayName:" + query + "\"";
            config.queryParameters.select = new String[]{"id", "displayName", "mail", "jobTitle", "department"};
            config.queryParameters.count = true;
            config.headers.add("ConsistencyLevel", "eventual");
        });
        if (response == null || response.getValue() == null) return List.of();
        return response.getValue().stream().map(this::toSummary).collect(Collectors.toList());
    }

    public PresenceSummary getMyPresence(GraphServiceClient client) {
        var presence = client.me().presence().get();
        if (presence == null) return null;
        String availability = presence.getAvailability() != null ? presence.getAvailability().toString() : null;
        String activity = presence.getActivity() != null ? presence.getActivity().toString() : null;
        return new PresenceSummary(presence.getId(), availability, activity);
    }

    public PresenceSummary getPresence(GraphServiceClient client, String userId) {
        var presence = client.users().byUserId(userId).presence().get();
        if (presence == null) return null;
        String availability = presence.getAvailability() != null ? presence.getAvailability().toString() : null;
        String activity = presence.getActivity() != null ? presence.getActivity().toString() : null;
        return new PresenceSummary(presence.getId(), availability, activity);
    }

    private UserSummary toSummary(User u) {
        if (u == null) return null;
        String email = u.getMail() != null ? u.getMail() : u.getUserPrincipalName();
        return new UserSummary(u.getId(), u.getDisplayName(), email, u.getJobTitle(), u.getDepartment());
    }
}
