package com.flabs.tools_execution_service.graph.service;

import java.io.ByteArrayInputStream;
import java.util.Base64;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.flabs.tools_execution_service.graph.model.FileSummary;
import com.flabs.tools_execution_service.graph.model.UploadFileRequest;
import com.microsoft.graph.models.DriveItem;
import com.microsoft.graph.serviceclient.GraphServiceClient;

@Service
public class DriveService {


    public List<FileSummary> listFiles(GraphServiceClient client, String folderId) {
        String driveId = getDriveId(client);
        String itemId = folderId != null ? folderId : "root";
        var response = client.drives().byDriveId(driveId).items().byDriveItemId(itemId).children().get();
        if (response == null || response.getValue() == null) return List.of();
        return response.getValue().stream().map(this::toSummary).collect(Collectors.toList());
    }

    public FileSummary getFile(GraphServiceClient client, String itemId) {
        String driveId = getDriveId(client);
        return toSummary(client.drives().byDriveId(driveId).items().byDriveItemId(itemId).get());
    }

    public FileSummary uploadFile(GraphServiceClient client, UploadFileRequest request) {
        String driveId = getDriveId(client);
        byte[] content = Base64.getDecoder().decode(request.base64Content());
        String itemId = request.parentFolderId() != null
                ? request.parentFolderId() + ":/" + request.fileName() + ":"
                : "root:/" + request.fileName() + ":";
        DriveItem result = client.drives().byDriveId(driveId).items().byDriveItemId(itemId).content().put(new ByteArrayInputStream(content));
        return toSummary(result);
    }

    public void deleteFile(GraphServiceClient client, String itemId) {
        String driveId = getDriveId(client);
        client.drives().byDriveId(driveId).items().byDriveItemId(itemId).delete();
    }

    private String getDriveId(GraphServiceClient client) {
        return client.me().drive().get().getId();
    }

    private FileSummary toSummary(DriveItem item) {
        if (item == null) return null;
        boolean isFolder = item.getFolder() != null;
        String downloadUrl = item.getAdditionalData() != null
                ? (String) item.getAdditionalData().get("@microsoft.graph.downloadUrl")
                : null;
        return new FileSummary(item.getId(), item.getName(), item.getSize(),
                item.getWebUrl(), isFolder, downloadUrl);
    }
}
