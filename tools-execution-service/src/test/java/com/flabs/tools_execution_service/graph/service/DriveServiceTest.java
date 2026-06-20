package com.flabs.tools_execution_service.graph.service;

import java.util.Base64;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.flabs.tools_execution_service.graph.model.FileSummary;
import com.flabs.tools_execution_service.graph.model.UploadFileRequest;
import com.microsoft.graph.models.Drive;
import com.microsoft.graph.models.DriveItem;
import com.microsoft.graph.models.DriveItemCollectionResponse;
import com.microsoft.graph.serviceclient.GraphServiceClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DriveServiceTest {

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    GraphServiceClient client;

    private final DriveService service = new DriveService();

    @Test
    void listFiles_noFolder_listsDriveRoot() {
        stubDriveId("drive-1");
        DriveItem item = buildDriveItem("file-1", "report.pdf", 2048L, false);
        DriveItemCollectionResponse response = mock(DriveItemCollectionResponse.class);
        when(response.getValue()).thenReturn(List.of(item));
        when(client.drives().byDriveId("drive-1").items().byDriveItemId("root").children().get())
                .thenReturn(response);

        List<FileSummary> result = service.listFiles(client, null);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).id()).isEqualTo("file-1");
        assertThat(result.get(0).name()).isEqualTo("report.pdf");
        assertThat(result.get(0).isFolder()).isFalse();
    }

    @Test
    void listFiles_withFolderId_listsSpecificFolder() {
        stubDriveId("drive-1");
        DriveItem item = buildDriveItem("sub-1", "subfolder", null, true);
        DriveItemCollectionResponse response = mock(DriveItemCollectionResponse.class);
        when(response.getValue()).thenReturn(List.of(item));
        when(client.drives().byDriveId("drive-1").items().byDriveItemId("folder-42").children().get())
                .thenReturn(response);

        List<FileSummary> result = service.listFiles(client, "folder-42");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).isFolder()).isTrue();
    }

    @Test
    void listFiles_nullResponse_returnsEmptyList() {
        stubDriveId("drive-1");
        when(client.drives().byDriveId("drive-1").items().byDriveItemId("root").children().get())
                .thenReturn(null);

        List<FileSummary> result = service.listFiles(client, null);

        assertThat(result).isEmpty();
    }

    @Test
    void getFile_returnsMappedFileSummary() {
        stubDriveId("drive-1");
        DriveItem item = buildDriveItem("file-99", "data.csv", 512L, false);
        when(client.drives().byDriveId("drive-1").items().byDriveItemId("file-99").get()).thenReturn(item);

        FileSummary result = service.getFile(client, "file-99");

        assertThat(result.id()).isEqualTo("file-99");
        assertThat(result.name()).isEqualTo("data.csv");
        assertThat(result.size()).isEqualTo(512L);
    }

    @Test
    void uploadFile_toRoot_usesRootPathItemId() {
        stubDriveId("drive-1");
        DriveItem uploaded = buildDriveItem("new-file-1", "hello.txt", 5L, false);
        when(client.drives().byDriveId("drive-1").items().byDriveItemId("root:/hello.txt:").content().put(any()))
                .thenReturn(uploaded);

        String base64 = Base64.getEncoder().encodeToString("hello".getBytes());
        FileSummary result = service.uploadFile(client, new UploadFileRequest("hello.txt", base64, null));

        assertThat(result.name()).isEqualTo("hello.txt");
    }

    @Test
    void uploadFile_toFolder_usesParentPathItemId() {
        stubDriveId("drive-1");
        DriveItem uploaded = buildDriveItem("new-file-2", "doc.txt", 10L, false);
        when(client.drives().byDriveId("drive-1").items().byDriveItemId("folder-5:/doc.txt:").content().put(any()))
                .thenReturn(uploaded);

        String base64 = Base64.getEncoder().encodeToString("content".getBytes());
        service.uploadFile(client, new UploadFileRequest("doc.txt", base64, "folder-5"));

        verify(client.drives().byDriveId("drive-1").items().byDriveItemId("folder-5:/doc.txt:").content()).put(any());
    }

    @Test
    void deleteFile_callsDeleteOnItem() {
        stubDriveId("drive-1");

        service.deleteFile(client, "file-77");

        verify(client.drives().byDriveId("drive-1").items().byDriveItemId("file-77")).delete();
    }

    // ── helpers ──────────────────────────────────────────────────────────────

    private void stubDriveId(String driveId) {
        Drive drive = mock(Drive.class);
        when(drive.getId()).thenReturn(driveId);
        when(client.me().drive().get()).thenReturn(drive);
    }

    private DriveItem buildDriveItem(String id, String name, Long size, boolean isFolder) {
        DriveItem item = mock(DriveItem.class);
        when(item.getId()).thenReturn(id);
        when(item.getName()).thenReturn(name);
        when(item.getSize()).thenReturn(size);
        when(item.getWebUrl()).thenReturn("https://onedrive.live.com/" + id);
        when(item.getFolder()).thenReturn(isFolder ? mock(com.microsoft.graph.models.Folder.class) : null);
        when(item.getAdditionalData()).thenReturn(Map.of());
        return item;
    }
}
