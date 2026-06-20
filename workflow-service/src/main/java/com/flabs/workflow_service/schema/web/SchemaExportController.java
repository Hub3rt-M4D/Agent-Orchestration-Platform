package com.flabs.workflow_service.schema.web;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.flabs.workflow_service.schema.service.SchemaExportService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/schemas")
public class SchemaExportController {

    private final SchemaExportService schemaExportService;

    public SchemaExportController(SchemaExportService schemaExportService) {
        this.schemaExportService = schemaExportService;
    }

    @PostMapping("/nodes")
    public ResponseEntity<NodeSchemaResponse> createNodeSchema(
            @Valid @RequestBody CreateNodeSchemaRequest request) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(schemaExportService.createNodeSchema(request));
    }

    @GetMapping("/nodes")
    public ResponseEntity<List<NodeSchemaResponse>> findAllNodeSchemas() {
        return ResponseEntity.ok(schemaExportService.findAllNodeSchemas());
    }

    @GetMapping("/nodes/department/{department}")
    public ResponseEntity<List<NodeSchemaResponse>> findNodeSchemasForDepartment(
            @PathVariable String department) {
        return ResponseEntity.ok(schemaExportService.findNodeSchemasForDepartment(department));
    }

    @DeleteMapping("/nodes/{id}")
    public ResponseEntity<Void> deleteNodeSchema(@PathVariable UUID id) {
        schemaExportService.deleteNodeSchema(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/workflows")
    public ResponseEntity<WorkflowSchemaResponse> createWorkflowSchema(
            @Valid @RequestBody CreateWorkflowSchemaRequest request) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(schemaExportService.createWorkflowSchema(request));
    }

    @GetMapping("/workflows")
    public ResponseEntity<List<WorkflowSchemaResponse>> findAllWorkflowSchemas() {
        return ResponseEntity.ok(schemaExportService.findAllWorkflowSchemas());
    }

    @GetMapping("/workflows/department/{department}")
    public ResponseEntity<List<WorkflowSchemaResponse>> findWorkflowSchemasForDepartment(
            @PathVariable String department) {
        return ResponseEntity.ok(schemaExportService.findWorkflowSchemasForDepartment(department));
    }

    @DeleteMapping("/workflows/{id}")
    public ResponseEntity<Void> deleteWorkflowSchema(@PathVariable UUID id) {
        schemaExportService.deleteWorkflowSchema(id);
        return ResponseEntity.noContent().build();
    }
}
