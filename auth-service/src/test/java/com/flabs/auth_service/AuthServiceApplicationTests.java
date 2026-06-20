package com.flabs.auth_service;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest(properties = {
		"eureka.client.enabled=false",
		"spring.cloud.discovery.enabled=false"
})
@AutoConfigureMockMvc
@Testcontainers
class AuthServiceApplicationTests {

	@Container
	@ServiceConnection
	static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Test
	void contextLoads() {
	}

	@ParameterizedTest
	@CsvSource({
			"admin@correo.com,admin123,ROLE_ADMIN",
			"ti@correo.com,ti123,ROLE_IT",
			"user@correo.com,user123,ROLE_USER"
	})
	void authenticateReturnsJwtToken(String email, String password, String role) throws Exception {
		mockMvc.perform(post("/authenticate").with(httpBasic(email, password)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.token").isString())
				.andExpect(jsonPath("$.refreshToken").isString())
				.andExpect(jsonPath("$.expiresAt").isString())
				.andExpect(jsonPath("$.expiresInSeconds").value(1800))
				.andExpect(jsonPath("$.refreshExpiresAt").isString())
				.andExpect(jsonPath("$.refreshExpiresInSeconds").value(604800))
				.andExpect(jsonPath("$.email").value(email))
				.andExpect(jsonPath("$.role").value(role));
	}

	@Test
	void refreshRotatesTokenAndReturnsNewJwt() throws Exception {
		String loginBody = mockMvc.perform(post("/authenticate").with(httpBasic("admin@correo.com", "admin123")))
				.andExpect(status().isOk())
				.andReturn()
				.getResponse()
				.getContentAsString();
		String refreshToken = objectMapper.readTree(loginBody).get("refreshToken").asText();

		mockMvc.perform(post("/refresh")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"refreshToken\":\"" + refreshToken + "\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.token").isString())
				.andExpect(jsonPath("$.refreshToken").isString())
				.andExpect(jsonPath("$.email").value("admin@correo.com"));
	}

	@Test
	void authenticateRequiresCredentials() throws Exception {
		mockMvc.perform(post("/authenticate"))
				.andExpect(status().isUnauthorized());
	}

}
