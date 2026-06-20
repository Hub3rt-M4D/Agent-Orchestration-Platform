package com.flabs.mcp_registry_service.server;

import tools.jackson.databind.cfg.DateTimeFeature;
import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("McpServerController")
class McpServerControllerTest {

    @Mock McpServerService service;
    @Mock McpDiscoveryService discoveryService;
    @Mock McpToolPolicyService policyService;

    private MockMvc mockMvc;
    private JsonMapper objectMapper;

    static final UUID SERVER_ID = UUID.fromString("aaaaaaaa-0000-0000-0000-000000000001");

    @BeforeEach
    void setUp() {
        objectMapper = JsonMapper.builder()
                .disable(DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS)
                .build();

        McpServerController controller = new McpServerController(service, discoveryService, policyService);
        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .setControllerAdvice(new McpExceptionHandler())
                .setMessageConverters(new JacksonJsonHttpMessageConverter(objectMapper))
                .build();
    }

    private McpServerResponse sseResponse(UUID id, String name, McpServerStatus status) {
        return new McpServerResponse(id, name, "desc", TransportType.SSE,
                "http://example.com/sse", null, null, null, null,
                status, null, LocalDateTime.now(), LocalDateTime.now());
    }

    @Nested
    @DisplayName("GET /mcp-servers")
    class FindAll {

        @Test
        @DisplayName("TC-MC-001: returns 200 with list of servers")
        void happyPath() throws Exception {
            when(service.findAll()).thenReturn(List.of(sseResponse(SERVER_ID, "GitHub", McpServerStatus.ACTIVE)));

            mockMvc.perform(get("/mcp-servers"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].name").value("GitHub"))
                    .andExpect(jsonPath("$[0].status").value("ACTIVE"))
                    .andExpect(jsonPath("$[0].transportType").value("SSE"));
        }

        @Test
        @DisplayName("TC-MC-002: returns 200 with empty array when no servers exist")
        void emptyList() throws Exception {
            when(service.findAll()).thenReturn(List.of());

            mockMvc.perform(get("/mcp-servers"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray())
                    .andExpect(jsonPath("$").isEmpty());
        }
    }

    @Nested
    @DisplayName("GET /mcp-servers/{id}")
    class FindById {

        @Test
        @DisplayName("TC-MC-003: returns 200 with server when found")
        void found() throws Exception {
            when(service.findById(SERVER_ID)).thenReturn(sseResponse(SERVER_ID, "GitHub", McpServerStatus.ACTIVE));

            mockMvc.perform(get("/mcp-servers/{id}", SERVER_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(SERVER_ID.toString()))
                    .andExpect(jsonPath("$.name").value("GitHub"));
        }

        @Test
        @DisplayName("TC-MC-004: returns 404 when server not found")
        void notFound() throws Exception {
            when(service.findById(SERVER_ID))
                    .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "MCP server not found"));

            mockMvc.perform(get("/mcp-servers/{id}", SERVER_ID))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.message").value("MCP server not found"));
        }
    }

    @Nested
    @DisplayName("POST /mcp-servers")
    class Create {

        @Test
        @DisplayName("TC-MC-005: returns 201 with created server on valid request")
        void created() throws Exception {
            McpServerRequest request = new McpServerRequest("GitHub", "desc", TransportType.SSE,
                    "http://example.com/sse", null, null, null, null, null);
            when(service.create(any())).thenReturn(sseResponse(SERVER_ID, "GitHub", McpServerStatus.ACTIVE));

            mockMvc.perform(post("/mcp-servers")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.name").value("GitHub"))
                    .andExpect(jsonPath("$.status").value("ACTIVE"));
        }

        @Test
        @DisplayName("TC-MC-006: returns 400 when name is blank")
        void blankName() throws Exception {
            mockMvc.perform(post("/mcp-servers")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"\",\"transportType\":\"SSE\",\"url\":\"http://example.com/sse\"}"))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("TC-MC-007: returns 400 when transportType is missing")
        void missingTransportType() throws Exception {
            mockMvc.perform(post("/mcp-servers")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"GitHub\",\"url\":\"http://example.com/sse\"}"))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("TC-MC-008: returns 409 on duplicate name")
        void conflict() throws Exception {
            McpServerRequest request = new McpServerRequest("GitHub", null, TransportType.SSE,
                    "http://example.com/sse", null, null, null, null, null);
            when(service.create(any()))
                    .thenThrow(new ResponseStatusException(HttpStatus.CONFLICT,
                            "An MCP server with that name already exists"));

            mockMvc.perform(post("/mcp-servers")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message").value("An MCP server with that name already exists"));
        }

        @Test
        @DisplayName("TC-MC-009: returns 400 when SSE server has no URL")
        void sseWithoutUrl() throws Exception {
            McpServerRequest request = new McpServerRequest("GitHub", null, TransportType.SSE,
                    null, null, null, null, null, null);
            when(service.create(any()))
                    .thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "url is required for SSE transport"));

            mockMvc.perform(post("/mcp-servers")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("url is required for SSE transport"));
        }
    }

    @Nested
    @DisplayName("PUT /mcp-servers/{id}")
    class Update {

        @Test
        @DisplayName("TC-MC-010: returns 200 with updated server")
        void updated() throws Exception {
            McpServerRequest request = new McpServerRequest("Updated", "new desc", TransportType.SSE,
                    "http://new.example.com/sse", null, null, null, null, null);
            when(service.update(eq(SERVER_ID), any()))
                    .thenReturn(sseResponse(SERVER_ID, "Updated", McpServerStatus.ACTIVE));

            mockMvc.perform(put("/mcp-servers/{id}", SERVER_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("Updated"));
        }

        @Test
        @DisplayName("TC-MC-011: returns 404 when server does not exist")
        void notFound() throws Exception {
            McpServerRequest request = new McpServerRequest("X", null, TransportType.SSE,
                    "http://example.com/sse", null, null, null, null, null);
            when(service.update(eq(SERVER_ID), any()))
                    .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "MCP server not found"));

            mockMvc.perform(put("/mcp-servers/{id}", SERVER_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("TC-MC-012: returns 409 when updated name conflicts with another server")
        void nameConflict() throws Exception {
            McpServerRequest request = new McpServerRequest("Existing", null, TransportType.SSE,
                    "http://example.com/sse", null, null, null, null, null);
            when(service.update(eq(SERVER_ID), any()))
                    .thenThrow(new ResponseStatusException(HttpStatus.CONFLICT,
                            "An MCP server with that name already exists"));

            mockMvc.perform(put("/mcp-servers/{id}", SERVER_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isConflict());
        }
    }

    @Nested
    @DisplayName("PATCH /mcp-servers/{id}/status")
    class UpdateStatus {

        @Test
        @DisplayName("TC-MC-013: returns 200 with updated status")
        void patchStatus() throws Exception {
            McpServerResponse inactive = sseResponse(SERVER_ID, "GitHub", McpServerStatus.INACTIVE);
            when(service.updateStatus(eq(SERVER_ID), any())).thenReturn(inactive);

            mockMvc.perform(patch("/mcp-servers/{id}/status", SERVER_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":\"INACTIVE\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("INACTIVE"));
        }

        @Test
        @DisplayName("TC-MC-014: returns 400 when status field is null")
        void nullStatus() throws Exception {
            mockMvc.perform(patch("/mcp-servers/{id}/status", SERVER_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":null}"))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("TC-MC-015: returns 400 when status value is invalid")
        void invalidStatus() throws Exception {
            mockMvc.perform(patch("/mcp-servers/{id}/status", SERVER_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":\"BROKEN\"}"))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("DELETE /mcp-servers/{id}")
    class Delete {

        @Test
        @DisplayName("TC-MC-016: returns 204 on successful deletion")
        void deleted() throws Exception {
            doNothing().when(service).delete(SERVER_ID);

            mockMvc.perform(delete("/mcp-servers/{id}", SERVER_ID))
                    .andExpect(status().isNoContent());
        }

        @Test
        @DisplayName("TC-MC-017: returns 404 when server does not exist")
        void notFound() throws Exception {
            doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "MCP server not found"))
                    .when(service).delete(SERVER_ID);

            mockMvc.perform(delete("/mcp-servers/{id}", SERVER_ID))
                    .andExpect(status().isNotFound());
        }
    }

    @Nested
    @DisplayName("GET /mcp-servers/{id}/tools")
    class DiscoverTools {

        @Test
        @DisplayName("TC-MC-018: returns 200 with tool list")
        void discovered() throws Exception {
            McpToolResponse tool = new McpToolResponse("search", "Search files", null);
            when(discoveryService.discoverTools(SERVER_ID)).thenReturn(List.of(tool));

            mockMvc.perform(get("/mcp-servers/{id}/tools", SERVER_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].name").value("search"))
                    .andExpect(jsonPath("$[0].description").value("Search files"));
        }

        @Test
        @DisplayName("TC-MC-019: returns 400 when server is inactive")
        void inactiveServer() throws Exception {
            when(discoveryService.discoverTools(SERVER_ID))
                    .thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "MCP server 'GitHub' is not active"));

            mockMvc.perform(get("/mcp-servers/{id}/tools", SERVER_ID))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("MCP server 'GitHub' is not active"));
        }

        @Test
        @DisplayName("TC-MC-020: returns 502 when upstream connection fails")
        void connectionFailed() throws Exception {
            when(discoveryService.discoverTools(SERVER_ID))
                    .thenThrow(new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                            "Failed to connect to MCP server 'GitHub': Connection refused"));

            mockMvc.perform(get("/mcp-servers/{id}/tools", SERVER_ID))
                    .andExpect(status().isBadGateway());
        }
    }

    @Nested
    @DisplayName("POST /mcp-servers/{id}/tools/{toolName}/call")
    class CallTool {

        @Test
        @DisplayName("TC-MC-021: returns 200 with tool result")
        void called() throws Exception {
            when(discoveryService.callTool(eq(SERVER_ID), eq("search"), any()))
                    .thenReturn(Map.of("text", "result content"));

            mockMvc.perform(post("/mcp-servers/{id}/tools/{toolName}/call", SERVER_ID, "search")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"query\":\"test\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.text").value("result content"));
        }

        @Test
        @DisplayName("TC-MC-022: returns 502 when tool returns an error")
        void toolError() throws Exception {
            when(discoveryService.callTool(eq(SERVER_ID), eq("search"), any()))
                    .thenThrow(new ResponseStatusException(HttpStatus.BAD_GATEWAY, "File not found"));

            mockMvc.perform(post("/mcp-servers/{id}/tools/{toolName}/call", SERVER_ID, "search")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isBadGateway())
                    .andExpect(jsonPath("$.message").value("File not found"));
        }

        @Test
        @DisplayName("TC-MC-023: returns 404 when server does not exist")
        void serverNotFound() throws Exception {
            when(discoveryService.callTool(eq(SERVER_ID), eq("search"), any()))
                    .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "MCP server not found"));

            mockMvc.perform(post("/mcp-servers/{id}/tools/{toolName}/call", SERVER_ID, "search")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isNotFound());
        }
    }
}
