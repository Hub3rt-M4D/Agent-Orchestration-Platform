package com.flabs.execution_service;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.flabs.execution_service.config.GoogleAiConfig;

@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
class ExecutionServiceApplicationTests {

	@Container
	@ServiceConnection
	static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

	// Prevents GoogleAiConfig.init() from checking GOOGLE_API_KEY env var in CI
	@MockitoBean
	GoogleAiConfig googleAiConfig;

	@Test
	void contextLoads() {
	}

}
