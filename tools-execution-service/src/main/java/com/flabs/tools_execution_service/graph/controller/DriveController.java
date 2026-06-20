package com.flabs.tools_execution_service.graph.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.flabs.tools_execution_service.graph.model.FileSummary;
import com.flabs.tools_execution_service.graph.model.UploadFileRequest;
import com.flabs.tools_execution_service.graph.service.DriveService;
import com.microsoft.graph.serviceclient.GraphServiceClient;

@RestController
@RequestMapping("/graph/drive")
public class DriveController {

    private final DriveService driveService;
    private final GraphServiceClient graphServiceClient;

    public DriveController(DriveService driveService, GraphServiceClient graphServiceClient) {
        this.driveService = driveService;
        this.graphServiceClient = graphServiceClient;
    }

    @GetMapping("/files")
    public ResponseEntity<List<FileSummary>> listFiles(@RequestParam(required = false) String folderId) {
        return ResponseEntity.ok(driveService.listFiles(graphServiceClient, folderId));
    }

    @GetMapping("/files/{id}")
    public ResponseEntity<FileSummary> getFile(@PathVariable String id) {
        return ResponseEntity.ok(driveService.getFile(graphServiceClient, id));
    }

    @PostMapping("/upload")
    public ResponseEntity<FileSummary> uploadFile(@RequestBody UploadFileRequest request) {
        return ResponseEntity.ok(driveService.uploadFile(graphServiceClient, request));
    }

    @DeleteMapping("/files/{id}")
    public ResponseEntity<Void> deleteFile(@PathVariable String id) {
        driveService.deleteFile(graphServiceClient, id);
        return ResponseEntity.noContent().build();
    }
}
