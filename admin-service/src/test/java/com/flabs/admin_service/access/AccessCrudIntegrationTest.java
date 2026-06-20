package com.flabs.admin_service.access;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flabs.admin_service.User.persistence.repository.UserRepository;
import com.flabs.admin_service.access.persistence.repository.AuthorityRepository;
import com.flabs.admin_service.access.persistence.repository.DepartmentRepository;
import com.flabs.admin_service.access.persistence.repository.RoleRepository;
import com.flabs.admin_service.access.persistence.repository.UserAuthorityRepository;
import com.flabs.admin_service.access.persistence.repository.UserDepartmentRepository;
import com.flabs.admin_service.access.persistence.repository.UserRoleRepository;

@SpringBootTest(properties = "app.access.seed.enabled=false")
@AutoConfigureMockMvc
@Testcontainers
class AccessCrudIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private AuthorityRepository authorityRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private UserRoleRepository userRoleRepository;

    @Autowired
    private UserAuthorityRepository userAuthorityRepository;

    @Autowired
    private UserDepartmentRepository userDepartmentRepository;

    @AfterEach
    void cleanDatabase() {
        userAuthorityRepository.deleteAll();
        userDepartmentRepository.deleteAll();
        userRoleRepository.deleteAll();
        userRepository.deleteAll();
        roleRepository.deleteAll();
        authorityRepository.deleteAll();
        departmentRepository.deleteAll();
    }

    @Test
    void roleCrud_happyPath() throws Exception {
        String roleId = createRole("role_user", "User");

        mockMvc.perform(get("/roles/{id}", roleId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(roleId)))
                .andExpect(jsonPath("$.code", is("ROLE_USER")));

        mockMvc.perform(put("/roles/{id}", roleId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "role_it",
                                  "name": "IT",
                                  "description": "Support and workflow schema view"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", is("ROLE_IT")))
                .andExpect(jsonPath("$.name", is("IT")));

        mockMvc.perform(get("/roles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(delete("/roles/{id}", roleId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/roles/{id}", roleId))
                .andExpect(status().isNotFound());
    }

    @Test
    void authorityCrud_withDuplicateCode_returnsConflict() throws Exception {
        createAuthority("Workflow:Execute", "Execute workflow");

        mockMvc.perform(post("/authorities")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "workflow:execute",
                                  "name": "Duplicate authority"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode", is("AUTHORITY_ALREADY_EXISTS")));
    }

    @Test
    void departmentCrud_happyPath() throws Exception {
        String departmentId = createDepartment("derecho", "Derecho");

        mockMvc.perform(get("/departments/{id}", departmentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(departmentId)))
                .andExpect(jsonPath("$.code", is("DERECHO")));

        mockMvc.perform(put("/departments/{id}", departmentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "contaduria",
                                  "name": "Contaduria",
                                  "description": "Accounting department"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code", is("CONTADURIA")))
                .andExpect(jsonPath("$.name", is("Contaduria")));

        mockMvc.perform(get("/departments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(delete("/departments/{id}", departmentId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/departments/{id}", departmentId))
                .andExpect(status().isNotFound());
    }

    @Test
    void accessAssignments_happyPath() throws Exception {
        String userId = createUser("access-user@example.com");
        String roleId = createRole("role_user", "User");
        String departmentId = createDepartment("derecho", "Derecho");
        String createWorkflowAuthorityId = createAuthority("workflow:create", "Create workflow");
        String executeWorkflowAuthorityId = createAuthority("workflow:execute", "Execute workflow");
        String assignedBy = UUID.randomUUID().toString();

        mockMvc.perform(post("/users/{userId}/roles/{roleId}", userId, roleId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assignedBy": "%s"
                                }
                                """.formatted(assignedBy)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(roleId)))
                .andExpect(jsonPath("$.code", is("ROLE_USER")));

        mockMvc.perform(get("/users/{userId}/roles", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].code", is("ROLE_USER")));

        mockMvc.perform(post("/users/{userId}/departments/{departmentId}", userId, departmentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assignedBy": "%s"
                                }
                                """.formatted(assignedBy)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(departmentId)))
                .andExpect(jsonPath("$.code", is("DERECHO")));

        mockMvc.perform(get("/users/{userId}/departments", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].code", is("DERECHO")));

        mockMvc.perform(post("/users/{userId}/authorities/{authorityId}", userId, createWorkflowAuthorityId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assignedBy": "%s"
                                }
                                """.formatted(assignedBy)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(createWorkflowAuthorityId)))
                .andExpect(jsonPath("$.code", is("workflow:create")));

        mockMvc.perform(post("/users/{userId}/authorities/{authorityId}", userId, executeWorkflowAuthorityId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "assignedBy": "%s"
                                }
                                """.formatted(assignedBy)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(executeWorkflowAuthorityId)))
                .andExpect(jsonPath("$.code", is("workflow:execute")));

        mockMvc.perform(get("/users/{userId}/authorities", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mockMvc.perform(delete("/users/{userId}/roles/{roleId}", userId, roleId))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/users/{userId}/departments/{departmentId}", userId, departmentId))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/users/{userId}/authorities/{authorityId}", userId, createWorkflowAuthorityId))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/users/{userId}/authorities/{authorityId}", userId, executeWorkflowAuthorityId))
                .andExpect(status().isNoContent());
    }

    @Test
    void principalRoleAndDepartment_areReplacedWhenReassigned() throws Exception {
        String userId = createUser("principal-user@example.com");
        String roleUserId = createRole("role_user", "User");
        String roleAdminId = createRole("role_admin", "Administrator");
        String derechoId = createDepartment("derecho", "Derecho");
        String contaduriaId = createDepartment("contaduria", "Contaduria");

        mockMvc.perform(post("/users/{userId}/roles/{roleId}", userId, roleUserId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/users/{userId}/roles/{roleId}", userId, roleAdminId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/users/{userId}/roles", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].code", is("ROLE_ADMIN")));

        mockMvc.perform(post("/users/{userId}/departments/{departmentId}", userId, derechoId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/users/{userId}/departments/{departmentId}", userId, contaduriaId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/users/{userId}/departments", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].code", is("CONTADURIA")));
    }

    @Test
    void assignRoleToMissingUser_returnsNotFound() throws Exception {
        String roleId = createRole("role_it", "IT");

        mockMvc.perform(post("/users/{userId}/roles/{roleId}", UUID.randomUUID(), roleId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode", is("USER_NOT_FOUND")));
    }

    private String createUser(String email) throws Exception {
        String response = mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "displayName": "Access User",
                                  "status": "ACTIVE"
                                }
                                """.formatted(email)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return readId(response);
    }

    private String createRole(String code, String name) throws Exception {
        String response = mockMvc.perform(post("/roles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "%s",
                                  "name": "%s",
                                  "description": "test role"
                                }
                                """.formatted(code, name)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return readId(response);
    }

    private String createAuthority(String code, String name) throws Exception {
        String response = mockMvc.perform(post("/authorities")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "%s",
                                  "name": "%s",
                                  "description": "test authority"
                                }
                                """.formatted(code, name)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return readId(response);
    }

    private String createDepartment(String code, String name) throws Exception {
        String response = mockMvc.perform(post("/departments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "%s",
                                  "name": "%s",
                                  "description": "test department"
                                }
                                """.formatted(code, name)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return readId(response);
    }

    private String readId(String response) throws Exception {
        JsonNode jsonNode = objectMapper.readTree(response);
        return jsonNode.get("id").asText();
    }
}
