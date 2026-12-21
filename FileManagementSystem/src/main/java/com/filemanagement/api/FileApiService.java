package com.filemanagement.api;

import com.filemanagement.model.FileCategory;
import com.filemanagement.model.FileRecord;
import com.filemanagement.model.Tag;

import java.io.*;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.*;

/**
 * Client-side file service.
 * Replaces FileDao and FileStorageService with REST API calls.
 */
public class FileApiService {

    private final ApiClient apiClient = ApiClient.getInstance();

    /**
     * Upload a file to the server.
     */
    public FileRecord uploadFile(Path localFile, Integer folderId) throws Exception {
        Map<String, String> fields = new HashMap<>();
        if (folderId != null) {
            fields.put("folderId", folderId.toString());
        }

        HttpResponse<String> response = apiClient.uploadFile("/api/files/upload", localFile, fields);

        if (response.statusCode() != 200) {
            String errorMsg = JsonUtil.getString(response.body(), "message");
            throw new RuntimeException(errorMsg != null ? errorMsg : "Upload failed");
        }

        String data = JsonUtil.getObject(response.body(), "data");
        return data != null ? parseFileRecord(data) : null;
    }

    /**
     * Download a file from the server to a local path (requires canDownload permission).
     */
    public void downloadFile(int fileId, Path targetPath) throws Exception {
        fetchFileStream("/api/files/download/" + fileId, targetPath, "Download");
    }

    /**
     * Fetch a file to a temporary preview path (requires canView permission).
     */
    public void downloadFileForPreview(int fileId, Path targetPath) throws Exception {
        fetchFileStream("/api/files/download/" + fileId + "?preview=true", targetPath, "View");
    }

    private void fetchFileStream(String endpoint, Path targetPath, String actionLabel) throws Exception {
        HttpResponse<InputStream> response = apiClient.downloadFile(endpoint);

        if (response.statusCode() != 200) {
            String serverMsg = null;
            try (InputStream errStream = response.body()) {
                if (errStream != null) {
                    String errBody = new String(errStream.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
                    serverMsg = JsonUtil.getString(errBody, "message");
                }
            } catch (Exception ignored) {}
            throw new RuntimeException(serverMsg != null && !serverMsg.isBlank()
                    ? serverMsg
                    : actionLabel + " failed: HTTP " + response.statusCode());
        }

        try (InputStream is = response.body()) {
            Files.copy(is, targetPath, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /**
     * List files in a folder (or root).
     */
    public List<FileRecord> listFiles(Integer folderId) throws Exception {
        String path = "/api/files";
        if (folderId != null) {
            path += "?folderId=" + folderId;
        }

        HttpResponse<String> response = apiClient.get(path);
        if (response.statusCode() != 200) {
            throw new RuntimeException("Failed to list files");
        }

        return parseFileList(response.body());
    }

    /**
     * Search files by filename.
     */
    public List<FileRecord> searchFiles(String query) throws Exception {
        HttpResponse<String> response = apiClient.get(
                "/api/files/search?q=" + java.net.URLEncoder.encode(query, "UTF-8"));

        if (response.statusCode() != 200) {
            return new ArrayList<>();
        }

        return parseFileList(response.body());
    }

    /**
     * Filter files by category.
     */
    public List<FileRecord> filterByCategory(String category) throws Exception {
        HttpResponse<String> response = apiClient.get("/api/files/category/" + category);

        if (response.statusCode() != 200) {
            return new ArrayList<>();
        }

        return parseFileList(response.body());
    }

    /**
     * Rename a file.
     */
    public FileRecord renameFile(int fileId, String newName) throws Exception {
        String json = JsonUtil.toJson("newName", newName);
        HttpResponse<String> response = apiClient.put("/api/files/" + fileId + "/rename", json);

        if (response.statusCode() != 200) {
            String errorMsg = JsonUtil.getString(response.body(), "message");
            throw new RuntimeException(errorMsg != null ? errorMsg : "Rename failed");
        }

        String data = JsonUtil.getObject(response.body(), "data");
        return data != null ? parseFileRecord(data) : null;
    }

    /**
     * Delete a file (move to trash).
     */
    public void deleteFile(int fileId) throws Exception {
        HttpResponse<String> response = apiClient.delete("/api/files/" + fileId);

        if (response.statusCode() != 200) {
            String errorMsg = JsonUtil.getString(response.body(), "message");
            throw new RuntimeException(errorMsg != null ? errorMsg : "Delete failed");
        }
    }

    /**
     * Restore a file from trash.
     */
    public void restoreFile(int fileId) throws Exception {
        HttpResponse<String> response = apiClient.post("/api/files/" + fileId + "/restore", "{}");

        if (response.statusCode() != 200) {
            String errorMsg = JsonUtil.getString(response.body(), "message");
            throw new RuntimeException(errorMsg != null ? errorMsg : "Restore failed");
        }
    }

    /**
     * Get storage stats for the current user.
     */
    public Map<String, Long> getStorageStats() throws Exception {
        HttpResponse<String> response = apiClient.get("/api/files/storage-stats");

        Map<String, Long> stats = new HashMap<>();
        if (response.statusCode() == 200) {
            String body = response.body();
            Long used = JsonUtil.getLong(body, "usedStorage");
            Long quota = JsonUtil.getLong(body, "storageQuota");
            Long fileCount = JsonUtil.getLong(body, "fileCount");
            Long folderCount = JsonUtil.getLong(body, "folderCount");

            stats.put("usedStorage", used != null ? used : 0L);
            stats.put("storageQuota", quota != null ? quota : 1073741824L);
            stats.put("fileCount", fileCount != null ? fileCount : 0L);
            stats.put("folderCount", folderCount != null ? folderCount : 0L);
        }
        return stats;
    }

    // ---- Parse helpers ----

    public List<FileRecord> parseFileList(String json) {
        List<FileRecord> files = new ArrayList<>();
        List<String> items = JsonUtil.splitArray(json);
        for (String item : items) {
            files.add(parseFileRecord(item));
        }
        return files;
    }

    private FileRecord parseFileRecord(String json) {
        FileRecord record = new FileRecord();
        Integer id = JsonUtil.getInt(json, "id");
        record.setId(id != null ? id : 0);
        record.setFilename(JsonUtil.getString(json, "filename"));
        record.setFileType(JsonUtil.getString(json, "fileType"));

        String category = JsonUtil.getString(json, "fileCategory");
        try {
            record.setFileCategory(FileCategory.valueOf(
                    category != null ? category : "OTHER"));
        } catch (IllegalArgumentException e) {
            record.setFileCategory(FileCategory.OTHER);
        }

        Long size = JsonUtil.getLong(json, "fileSize");
        record.setFileSize(size != null ? size : 0L);

        record.setFolderId(JsonUtil.getInt(json, "folderId"));

        Integer ownerId = JsonUtil.getInt(json, "ownerId");
        record.setOwnerId(ownerId != null ? ownerId : 0);

        // Owner name and share permissions (returned by sharing endpoint)
        String ownerName = JsonUtil.getString(json, "ownerName");
        if (ownerName != null) record.setOwnerName(ownerName);

        record.setCanView(JsonUtil.getBoolean(json, "canView"));
        record.setCanDownload(JsonUtil.getBoolean(json, "canDownload"));
        record.setCanEdit(JsonUtil.getBoolean(json, "canEdit"));
        record.setCanDelete(JsonUtil.getBoolean(json, "canDelete"));
        record.setCanShare(JsonUtil.getBoolean(json, "canShare"));

        record.setChecksum(JsonUtil.getString(json, "checksum"));

        return record;
    }

    /**
     * Parse tags from a file's JSON response (used by DashboardController to
     * populate ItemEntry tags separately).
     */
    public List<Tag> parseFileTags(String fileJson) {
        List<Tag> tags = new ArrayList<>();
        String tagsArray = JsonUtil.getArray(fileJson, "tags");
        if (tagsArray != null) {
            List<String> tagItems = JsonUtil.splitArray(tagsArray);
            for (String tagJson : tagItems) {
                Tag tag = new Tag();
                Integer tagId = JsonUtil.getInt(tagJson, "tagId");
                tag.setTagId(tagId != null ? tagId : 0);
                tag.setName(JsonUtil.getString(tagJson, "name"));
                tag.setColor(JsonUtil.getString(tagJson, "color"));
                tags.add(tag);
            }
        }
        return tags;
    }
}
