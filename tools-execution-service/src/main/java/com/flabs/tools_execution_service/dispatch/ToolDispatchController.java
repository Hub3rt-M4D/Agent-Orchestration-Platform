package com.flabs.tools_execution_service.dispatch;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/tools")
public class ToolDispatchController {

    private final ToolDispatchService toolDispatchService;

    public ToolDispatchController(ToolDispatchService toolDispatchService) {
        this.toolDispatchService = toolDispatchService;
    }

    @PostMapping("/{toolName}")
    public ResponseEntity<Object> executeTool(
            @PathVariable String toolName,
            @RequestHeader(value = "X-Tool-Token", required = false) String token,
            @RequestBody Map<String, Object> arguments) throws Exception {
        return ResponseEntity.ok(toolDispatchService.dispatch(toolName, token, arguments));
    }
}
