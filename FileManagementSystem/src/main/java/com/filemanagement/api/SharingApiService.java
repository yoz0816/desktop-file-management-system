package com.filemanagement.api;

import java.net.http.HttpResponse;
import java.util.*;

/**
 * Client-side sharing service.
 * Replaces SharingDao with REST API calls.
 */
public class SharingApiService {

    private final ApiClient apiClient = ApiClient.getInstance();

    /**
     * Share a file with another user.
     */
    public Map<String, String> shareFile(int fileId, String targetUsername,
                                          boolean canView, boolean canDownload,
                                          boolean canEdit, boolean canDelete,
                                          boolean canShare) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("fileId", fileId);
        body.put("targetUsername", targetUsername);
        body.put("canView", canView);
        body.put("canDownload", canDownload);
        body.put("canEdit", canEdit);
        body.put("canDelete", canDelete);
        body.put("canShare", canShare);
        String json = JsonUtil.mapToJson(body);

        HttpResponse<String> response = apiClient.post("/api/sharing", json);

        if (response.statusCode() != 200) {
            String errorMsg = JsonUtil.getString(response.body(), "message");
            throw new RuntimeException(errorMsg != null ? errorMsg : "Share failed");
        }

        Map<String, String> result = new HashMap<>();
        String data = JsonUtil.getObject(response.body(), "data");
        if (data != null) {
            result.put("shareId", String.valueOf(JsonUtil.getInt(data, "shareId")));
            result.put("sharedWith", JsonUtil.getString(data, "sharedWith"));
            result.put("filename", JsonUtil.getString(data, "filename"));
        }
        return result;
    }

    /**
     * Revoke a file share.
     */
    public void revokeShare(int shareId) throws Exception {
        HttpResponse<String> response = apiClient.delete("/api/sharing/" + shareId);

        if (response.statusCode() != 200) {
            String errorMsg = JsonUtil.getString(response.body(), "message");
            throw new RuntimeException(errorMsg != null ? errorMsg : "Revoke failed");
        }
    }

    /**
     * Get files shared with the current user as JSON.
     */
    public String getSharedWithMe() throws Exception {
        HttpResponse<String> response = apiClient.get("/api/sharing/shared-with-me");
        return response.body();
    }

    /**
     * Get files shared with the current user as FileRecord list.
     */
    public List<com.filemanagement.model.FileRecord> getSharedWithMeFiles() {
        try {
            HttpResponse<String> response = apiClient.get("/api/sharing/shared-with-me");
            if (response.statusCode() == 200) {
                String body = response.body();
                String data = JsonUtil.getArray(body, "data");
                return new FileApiService().parseFileList(data != null ? data : body);
            }
        } catch (Exception ignored) {}
        return new ArrayList<>();
    }

    /**
     * Get files shared by the current user.
     */
    public String getSharedByMe() throws Exception {
        HttpResponse<String> response = apiClient.get("/api/sharing/shared-by-me");
        return response.body();
    }
}
