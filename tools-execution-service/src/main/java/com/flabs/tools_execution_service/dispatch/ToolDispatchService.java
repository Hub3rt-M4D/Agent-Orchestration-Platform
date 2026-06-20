package com.flabs.tools_execution_service.dispatch;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.flabs.tools_execution_service.gitlab.config.GitLabClientConfig;
import com.flabs.tools_execution_service.gitlab.model.CreateBranchRequest;
import com.flabs.tools_execution_service.gitlab.model.CreateIssueRequest;
import com.flabs.tools_execution_service.gitlab.service.BranchService;
import com.flabs.tools_execution_service.gitlab.service.IssueService;
import com.flabs.tools_execution_service.gitlab.service.ProjectService;
import com.flabs.tools_execution_service.gitlab.service.RepositoryFileService;
import com.flabs.tools_execution_service.graph.config.GraphClientConfig;
import com.flabs.tools_execution_service.graph.model.CreateEventRequest;
import com.flabs.tools_execution_service.graph.model.SendMailRequest;
import com.flabs.tools_execution_service.graph.model.SendTeamsMessageRequest;
import com.flabs.tools_execution_service.graph.model.UpdateEventRequest;
import com.flabs.tools_execution_service.graph.service.GraphHttpToolClient;
import com.flabs.tools_execution_service.graph.service.CalendarService;
import com.flabs.tools_execution_service.graph.service.DriveService;
import com.flabs.tools_execution_service.graph.service.MailService;
import com.flabs.tools_execution_service.graph.service.TeamsService;
import com.flabs.tools_execution_service.graph.service.UserService;
import com.microsoft.graph.serviceclient.GraphServiceClient;

import org.gitlab4j.api.GitLabApi;

@Service
public class ToolDispatchService {

    private final GitLabClientConfig gitLabClientConfig;
    private final ProjectService projectService;
    private final IssueService issueService;
    private final BranchService branchService;
    private final RepositoryFileService repositoryFileService;

    private final GraphClientConfig graphClientConfig;
    private final MailService mailService;
    private final CalendarService calendarService;
    private final TeamsService teamsService;
    private final DriveService driveService;
    private final UserService userService;
    private final GraphHttpToolClient graphHttpToolClient;

    public ToolDispatchService(
            GitLabClientConfig gitLabClientConfig,
            ProjectService projectService,
            IssueService issueService,
            BranchService branchService,
            RepositoryFileService repositoryFileService,
            GraphClientConfig graphClientConfig,
            MailService mailService,
            CalendarService calendarService,
            TeamsService teamsService,
            DriveService driveService,
            UserService userService,
            GraphHttpToolClient graphHttpToolClient) {
        this.gitLabClientConfig = gitLabClientConfig;
        this.projectService = projectService;
        this.issueService = issueService;
        this.branchService = branchService;
        this.repositoryFileService = repositoryFileService;
        this.graphClientConfig = graphClientConfig;
        this.mailService = mailService;
        this.calendarService = calendarService;
        this.teamsService = teamsService;
        this.driveService = driveService;
        this.userService = userService;
        this.graphHttpToolClient = graphHttpToolClient;
    }

    public Object dispatch(String toolName, String token, Map<String, Object> arguments) throws Exception {
        Map<String, Object> safeArguments = arguments == null ? Map.of() : arguments;
        if (isMicrosoftGraphTool(toolName)) {
            String graphToken = graphToken(token);
            if (usesDirectGraphHttp(graphToken)) {
                return graphHttpToolClient.dispatch(toolName, graphToken, safeArguments);
            }
            return dispatchMicrosoftGraphTool(toolName, graphClient(graphToken), safeArguments);
        }

        return switch (toolName) {
            // ── GitLab ────────────────────────────────────────────────────────
            case "create_repository" -> projectService.createProject(
                    gitLabApi(token),
                    str(safeArguments, "name"),
                    str(safeArguments, "description"),
                    str(safeArguments, "visibility"),
                    bool(safeArguments, "initialize_with_readme"));
            case "create_issue" -> issueService.createIssue(
                    gitLabApi(token),
                    longVal(safeArguments, "project_id"),
                    new CreateIssueRequest(
                            str(safeArguments, "title"),
                            str(safeArguments, "description"),
                            strList(safeArguments, "labels"),
                            null));
            case "create_branch" -> branchService.createBranch(
                    gitLabApi(token),
                    longVal(safeArguments, "project_id"),
                    new CreateBranchRequest(str(safeArguments, "name"), str(safeArguments, "ref")));
            case "get_file_contents" -> repositoryFileService.getFile(
                    gitLabApi(token),
                    longVal(safeArguments, "project_id"),
                    str(safeArguments, "file_path"),
                    strDefault(safeArguments, "ref", "main"));
            case "list_projects" -> projectService.listProjects(
                    gitLabApi(token),
                    str(safeArguments, "search"),
                    intVal(safeArguments, "limit", 20));
            case "list_issues" -> issueService.listIssues(
                    gitLabApi(token),
                    longVal(safeArguments, "project_id"),
                    str(safeArguments, "state"),
                    intVal(safeArguments, "limit", 20));
            case "list_branches" -> branchService.listBranches(
                    gitLabApi(token),
                    longVal(safeArguments, "project_id"));
            default -> throw new IllegalArgumentException("Unknown tool: " + toolName);
        };
    }

    private Object dispatchMicrosoftGraphTool(
            String toolName,
            GraphServiceClient graphClient,
            Map<String, Object> arguments) throws Exception {
        return switch (toolName) {
            // ── Microsoft Graph: Mail ─────────────────────────────────────────
            case "list_emails" -> mailService.listMessages(
                    graphClient,
                    intVal(arguments, "top", 20),
                    str(arguments, "filter"));
            case "get_email" -> mailService.getMessage(
                    graphClient,
                    str(arguments, "id"));
            case "send_email" -> {
                mailService.sendMail(graphClient, new SendMailRequest(
                        strList(arguments, "to"),
                        strList(arguments, "cc"),
                        strList(arguments, "bcc"),
                        str(arguments, "subject"),
                        str(arguments, "body"),
                        bool(arguments, "html_body") != null && bool(arguments, "html_body"),
                        bool(arguments, "save_to_sent_items") == null || bool(arguments, "save_to_sent_items")));
                yield Map.of("status", "sent");
            }
            case "delete_email" -> {
                mailService.deleteMail(graphClient, str(arguments, "id"));
                yield Map.of("status", "deleted");
            }

            // ── Microsoft Graph: Calendar ─────────────────────────────────────
            case "list_calendar_events" -> calendarService.listEvents(
                    graphClient,
                    intVal(arguments, "top", 20),
                    str(arguments, "filter"));
            case "get_calendar_event" -> calendarService.getEvent(
                    graphClient,
                    str(arguments, "id"));
            case "create_calendar_event" -> calendarService.createEvent(
                    graphClient,
                    new CreateEventRequest(
                            str(arguments, "subject"),
                            str(arguments, "body"),
                            bool(arguments, "html_body") != null && bool(arguments, "html_body"),
                            str(arguments, "start_date_time"),
                            str(arguments, "end_date_time"),
                            strDefault(arguments, "time_zone", "UTC"),
                            strList(arguments, "attendee_emails"),
                            str(arguments, "location")));
            case "update_calendar_event" -> calendarService.updateEvent(
                    graphClient,
                    str(arguments, "id"),
                    new UpdateEventRequest(
                            str(arguments, "subject"),
                            str(arguments, "body"),
                            bool(arguments, "html_body") != null && bool(arguments, "html_body"),
                            str(arguments, "start_date_time"),
                            str(arguments, "end_date_time"),
                            strDefault(arguments, "time_zone", "UTC"),
                            strList(arguments, "attendee_emails"),
                            str(arguments, "location")));
            case "delete_calendar_event" -> {
                calendarService.deleteEvent(graphClient, str(arguments, "id"));
                yield Map.of("status", "deleted");
            }

            // ── Microsoft Graph: Teams ────────────────────────────────────────
            case "list_teams" -> teamsService.listJoinedTeams(graphClient);
            case "list_team_channels" -> teamsService.listChannels(
                    graphClient,
                    str(arguments, "team_id"));
            case "send_channel_message" -> teamsService.sendChannelMessage(
                    graphClient,
                    str(arguments, "team_id"),
                    str(arguments, "channel_id"),
                    new SendTeamsMessageRequest(
                            str(arguments, "content"),
                            bool(arguments, "html_content") != null && bool(arguments, "html_content")));
            case "list_channel_messages" -> teamsService.listChannelMessages(
                    graphClient,
                    str(arguments, "team_id"),
                    str(arguments, "channel_id"));
            case "list_chats" -> teamsService.listChats(graphClient);
            case "send_chat_message" -> teamsService.sendChatMessage(
                    graphClient,
                    str(arguments, "chat_id"),
                    new SendTeamsMessageRequest(
                            str(arguments, "content"),
                            bool(arguments, "html_content") != null && bool(arguments, "html_content")));
            case "list_chat_messages" -> teamsService.listChatMessages(
                    graphClient,
                    str(arguments, "chat_id"));

            // ── Microsoft Graph: OneDrive ─────────────────────────────────────
            case "list_drive_files" -> driveService.listFiles(
                    graphClient,
                    str(arguments, "folder_id"));
            case "get_drive_file" -> driveService.getFile(
                    graphClient,
                    str(arguments, "id"));
            case "delete_drive_file" -> {
                driveService.deleteFile(graphClient, str(arguments, "id"));
                yield Map.of("status", "deleted");
            }

            // ── Microsoft Graph: User ─────────────────────────────────────────
            case "get_me" -> userService.getMe(graphClient);
            case "search_users" -> userService.searchUsers(
                    graphClient,
                    str(arguments, "q"));
            case "get_my_presence" -> userService.getMyPresence(graphClient);

            default -> throw new IllegalArgumentException("Unknown tool: " + toolName);
        };
    }

    private String graphToken(String token) {
        String resolvedToken = normalizeGraphAccessToken(token != null && !token.isBlank()
                ? token
                : graphClientConfig.configuredAccessToken());
        if (resolvedToken == null || resolvedToken.isBlank()) {
            throw new IllegalArgumentException(
                    "Microsoft Graph access token is missing. Configure MICROSOFT_GRAPH_ACCESS_TOKEN "
                            + "or send X-Tool-Token.");
        }
        return resolvedToken;
    }

    private GraphServiceClient graphClient(String token) {
        return graphClientConfig.graphClientFor(token);
    }

    private boolean usesDirectGraphHttp(String token) {
        return token != null && !token.isBlank() && !token.contains(".");
    }

    private String normalizeGraphAccessToken(String token) {
        if (token == null) {
            return null;
        }
        String normalized = token.trim();
        if (normalized.length() >= 2 && normalized.startsWith("\"") && normalized.endsWith("\"")) {
            normalized = normalized.substring(1, normalized.length() - 1).trim();
        }
        if (normalized.regionMatches(true, 0, "Bearer ", 0, "Bearer ".length())) {
            normalized = normalized.substring("Bearer ".length()).trim();
        }
        if (normalized.endsWith("<")) {
            normalized = normalized.substring(0, normalized.length() - 1).trim();
        }
        return normalized;
    }

    private boolean isMicrosoftGraphTool(String toolName) {
        return switch (toolName) {
            case "list_emails",
                    "get_email",
                    "send_email",
                    "delete_email",
                    "list_calendar_events",
                    "get_calendar_event",
                    "create_calendar_event",
                    "update_calendar_event",
                    "delete_calendar_event",
                    "list_teams",
                    "list_team_channels",
                    "send_channel_message",
                    "list_channel_messages",
                    "list_chats",
                    "send_chat_message",
                    "list_chat_messages",
                    "list_drive_files",
                    "get_drive_file",
                    "delete_drive_file",
                    "get_me",
                    "search_users",
                    "get_my_presence" -> true;
            default -> false;
        };
    }

    private GitLabApi gitLabApi(String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("GitLab token is required");
        }
        return gitLabClientConfig.gitLabApiFor(token);
    }

    private String str(Map<String, Object> args, String key) {
        Object value = args.get(key);
        return value != null ? String.valueOf(value) : null;
    }

    private String strDefault(Map<String, Object> args, String key, String defaultValue) {
        String value = str(args, key);
        return (value == null || value.isBlank()) ? defaultValue : value;
    }

    private Long longVal(Map<String, Object> args, String key) {
        Object value = args.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof Number n) {
            return n.longValue();
        }
        return Long.parseLong(String.valueOf(value));
    }

    private int intVal(Map<String, Object> args, String key, int defaultValue) {
        Object value = args.get(key);
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Number n) {
            return n.intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private Boolean bool(Map<String, Object> args, String key) {
        Object value = args.get(key);
        if (value instanceof Boolean b) {
            return b;
        }
        return value != null ? Boolean.parseBoolean(String.valueOf(value)) : null;
    }

    @SuppressWarnings("unchecked")
    private List<String> strList(Map<String, Object> args, String key) {
        Object value = args.get(key);
        if (value instanceof List<?> list) {
            return (List<String>) list;
        }
        return null;
    }
}
