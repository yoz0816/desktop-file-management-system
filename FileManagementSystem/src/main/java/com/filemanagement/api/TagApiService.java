package com.filemanagement.api;

import com.filemanagement.model.Tag;

import java.net.http.HttpResponse;
import java.util.*;

/**
 * Client-side tag service.
 * Replaces TagDao with REST API calls.
 */
public class TagApiService {

    private final ApiClient apiClient = ApiClient.getInstance();

    /**
     * Get all tags for the current user.
     */
    public List<Tag> getUserTags() throws Exception {
        HttpResponse<String> response = apiClient.get("/api/tags");

        if (response.statusCode() != 200) {
            return new ArrayList<>();
        }

        return parseTagList(response.body());
    }

    /**
     * Create a new tag.
     */
    public Tag createTag(String name, String color) throws Exception {
        String json = JsonUtil.toJson("name", name, "color", color);
        HttpResponse<String> response = apiClient.post("/api/tags", json);

        if (response.statusCode() != 200) {
            String errorMsg = JsonUtil.getString(response.body(), "message");
            throw new RuntimeException(errorMsg != null ? errorMsg : "Failed to create tag");
        }

        String data = JsonUtil.getObject(response.body(), "data");
        return data != null ? parseTag(data) : null;
    }

    /**
     * Update a tag.
     */
    public Tag updateTag(int tagId, String name, String color) throws Exception {
        String json = JsonUtil.toJson("name", name, "color", color);
        HttpResponse<String> response = apiClient.put("/api/tags/" + tagId, json);

        if (response.statusCode() != 200) {
            String errorMsg = JsonUtil.getString(response.body(), "message");
            throw new RuntimeException(errorMsg != null ? errorMsg : "Failed to update tag");
        }

        String data = JsonUtil.getObject(response.body(), "data");
        return data != null ? parseTag(data) : null;
    }

    /**
     * Delete a tag.
     */
    public void deleteTag(int tagId) throws Exception {
        HttpResponse<String> response = apiClient.delete("/api/tags/" + tagId);

        if (response.statusCode() != 200) {
            String errorMsg = JsonUtil.getString(response.body(), "message");
            throw new RuntimeException(errorMsg != null ? errorMsg : "Failed to delete tag");
        }
    }

    /**
     * Assign tags to a file.
     */
    public void assignTagsToFile(int fileId, List<Integer> tagIds) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("fileId", fileId);
        body.put("tagIds", tagIds);
        String json = JsonUtil.mapToJson(body);

        HttpResponse<String> response = apiClient.post("/api/tags/assign", json);

        if (response.statusCode() != 200) {
            String errorMsg = JsonUtil.getString(response.body(), "message");
            throw new RuntimeException(errorMsg != null ? errorMsg : "Failed to assign tags");
        }
    }

    // ---- Parse helpers ----

    private List<Tag> parseTagList(String json) {
        List<Tag> tags = new ArrayList<>();
        List<String> items = JsonUtil.splitArray(json);
        for (String item : items) {
            tags.add(parseTag(item));
        }
        return tags;
    }

    private Tag parseTag(String json) {
        Tag tag = new Tag();
        Integer id = JsonUtil.getInt(json, "tagId");
        tag.setTagId(id != null ? id : 0);
        tag.setName(JsonUtil.getString(json, "name"));
        tag.setColor(JsonUtil.getString(json, "color"));
        return tag;
    }
}
