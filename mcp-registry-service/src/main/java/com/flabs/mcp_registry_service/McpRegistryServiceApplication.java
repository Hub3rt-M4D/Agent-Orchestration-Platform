package com.flabs.mcp_registry_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class McpRegistryServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(McpRegistryServiceApplication.class, args);
    }
}
