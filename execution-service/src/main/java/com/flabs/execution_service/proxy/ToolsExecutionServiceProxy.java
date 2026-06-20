package com.flabs.execution_service.proxy;

import java.util.Map;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "tools-execution-service", url = "${tools-execution-service.url:}")
public interface ToolsExecutionServiceProxy {

    @PostMapping("/tools/{toolName}")
    Object executeTool(
            @PathVariable String toolName,
            @RequestHeader(value = "X-Tool-Token", required = false) String token,
            @RequestBody Map<String, Object> arguments);
}
