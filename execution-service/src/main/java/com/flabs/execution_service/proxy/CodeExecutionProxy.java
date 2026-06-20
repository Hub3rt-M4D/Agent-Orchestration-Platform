package com.flabs.execution_service.proxy;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "sandbox-lifecicle-service", url = "${sandbox-lifecicle-service.url:}", path = "/sandbox")
public interface CodeExecutionProxy {

    @PostMapping("/exec")
    SandboxExecResponse exec(@RequestBody SandboxExecRequest request);

    @PostMapping("/containers")
    SandboxCreateResponse createContainer(@RequestBody SandboxCreateRequest request);

    @DeleteMapping("/containers/{containerId}")
    void deleteContainer(@PathVariable("containerId") String containerId);

    record SandboxExecRequest(
            String code,
            String runtime,
            @JsonProperty("timeout_seconds") Integer timeoutSeconds) {
    }

    record SandboxExecResponse(
            boolean success,
            @JsonProperty("container_id") String containerId,
            String runtime,
            String output,
            @JsonProperty("exit_code") Integer exitCode) {
    }

    record SandboxCreateRequest(
            String runtime,
            @JsonProperty("memory_mb") int memoryMb,
            @JsonProperty("cpu_cores") double cpuCores) {
    }

    record SandboxCreateResponse(
            boolean success,
            @JsonProperty("container_id") String containerId,
            @JsonProperty("container_name") String containerName,
            String image,
            String status,
            String output) {
    }
}
