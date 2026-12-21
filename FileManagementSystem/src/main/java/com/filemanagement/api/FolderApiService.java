package com.filemanagement.api;

import com.filemanagement.model.Folder;

import java.net.http.HttpResponse;
import java.util.*;

/**
 * Client-side folder service.
 * Replaces FolderDao with REST API calls.
 */
public class FolderApiService {

    private final ApiClient apiClient = ApiClient.getInstance();

    /**
     * List folders in a parent (or root if parentId is null).
     */
    public List<Folder> listFolders(Integer parentId) throws Exception {
        String path = "/api/folders";
        if (parentId != null) {
            path += "?parentId=" + parentId;
        }

        HttpResponse<String> response = apiClient.get(path);
        if (response.statusCode() != 200) {
            return new ArrayList<>();
        }

        return parseFolderList(response.body());
    }

    /**
     * Get a specific folder.
     */
    public Folder getFolder(int folderId) throws Exception {
        HttpResponse<String> response = apiClient.get("/api/folders/" + folderId);
        if (response.statusCode() != 200) {
            throw new RuntimeException("Folder not found");
        }
        return parseFolder(response.body());
    }

    /**
     * Create a new folder.
     */
    public Folder createFolder(String name, Integer parentId) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", name);
        if (parentId != null) {
            body.put("parentId", parentId);
        }
        String json = JsonUtil.mapToJson(body);

        HttpResponse<String> response = apiClient.post("/api/folders", json);

        if (response.statusCode() != 200) {
            String errorMsg = JsonUtil.getString(response.body(), "message");
            throw new RuntimeException(errorMsg != null ? errorMsg : "Failed to create folder");
        }

        String data = JsonUtil.getObject(response.body(), "data");
        return data != null ? parseFolder(data) : null;
    }

    /**
     * Rename a folder.
     */
    public Folder renameFolder(int folderId, String newName) throws Exception {
        String json = JsonUtil.toJson("newName", newName);
        HttpResponse<String> response = apiClient.put("/api/folders/" + folderId + "/rename", json);

        if (response.statusCode() != 200) {
            String errorMsg = JsonUtil.getString(response.body(), "message");
            throw new RuntimeException(errorMsg != null ? errorMsg : "Rename failed");
        }

        String data = JsonUtil.getObject(response.body(), "data");
        return data != null ? parseFolder(data) : null;
    }

    /**
     * Delete a folder (move to trash).
     */
    public void deleteFolder(int folderId) throws Exception {
        HttpResponse<String> response = apiClient.delete("/api/folders/" + folderId);

        if (response.statusCode() != 200) {
            String errorMsg = JsonUtil.getString(response.body(), "message");
            throw new RuntimeException(errorMsg != null ? errorMsg : "Delete failed");
        }
    }

    // ---- Parse helpers ----

    private List<Folder> parseFolderList(String json) {
        List<Folder> folders = new ArrayList<>();
        List<String> items = JsonUtil.splitArray(json);
        for (String item : items) {
            folders.add(parseFolder(item));
        }
        return folders;
    }

    private Folder parseFolder(String json) {
        Folder folder = new Folder();
        Integer id = JsonUtil.getInt(json, "id");
        folder.setId(id != null ? id : 0);
        folder.setName(JsonUtil.getString(json, "name"));
        folder.setParentId(JsonUtil.getInt(json, "parentId"));

        Integer ownerId = JsonUtil.getInt(json, "ownerId");
        folder.setOwnerId(ownerId != null ? ownerId : 0);

        folder.setPath(JsonUtil.getString(json, "path"));
        return folder;
    }
}
