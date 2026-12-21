package com.filemanagement.api;

import com.filemanagement.model.ActivityLog;
import com.filemanagement.model.User;

import java.net.http.HttpResponse;
import java.util.*;

/**
 * Client-side activity log service.
 * Replaces ActivityLogDao with REST API calls.
 */
public class ActivityLogApiService {

    private final ApiClient apiClient = ApiClient.getInstance();

    /**
     * Get recent activity for the current user.
     */
    public List<ActivityLog> getMyActivity() throws Exception {
        HttpResponse<String> response = apiClient.get("/api/activity");

        if (response.statusCode() != 200) {
            return new ArrayList<>();
        }

        return parseActivityList(response.body());
    }

    /**
     * Get all recent activity (admin or authorized manager).
     */
    public List<ActivityLog> getAllActivity() throws Exception {
        HttpResponse<String> response = apiClient.get("/api/activity/all");

        if (response.statusCode() != 200) {
            throw new RuntimeException("HTTP " + response.statusCode() + ": Access denied");
        }

        return parseActivityList(response.body());
    }

    /**
     * Check whether Administrators currently allow Managers to view the Activity Logs catalog.
     */
    public boolean isManagersActivityAllowed() {
        try {
            HttpResponse<String> response = apiClient.get("/api/activity/manager-access");
            if (response.statusCode() == 200) {
                String data = JsonUtil.getObject(response.body(), "data");
                Boolean allowed = JsonUtil.getBoolean(data != null ? data : response.body(), "allowed");
                return Boolean.TRUE.equals(allowed);
            }
        } catch (Exception ignored) {}
        return false;
    }

    /**
     * Admin-only: allow or revoke Manager access to the Activity Logs catalog.
     */
    public boolean setManagersActivityAllowed(boolean allowed) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("allowed", allowed);
        HttpResponse<String> response = apiClient.put("/api/activity/manager-access", JsonUtil.mapToJson(body));
        if (response.statusCode() != 200) {
            String msg = JsonUtil.getString(response.body(), "message");
            throw new RuntimeException(msg != null ? msg : "Failed to update setting (HTTP " + response.statusCode() + ")");
        }
        String data = JsonUtil.getObject(response.body(), "data");
        Boolean result = JsonUtil.getBoolean(data != null ? data : response.body(), "allowed");
        return result != null ? result : allowed;
    }

    /**
     * Search users by query (for sharing) or list all users when query is empty.
     */
    public List<User> searchUsers(String query) throws Exception {
        String endpoint = (query == null || query.isEmpty())
                ? "/api/users"
                : "/api/users/search?q=" + java.net.URLEncoder.encode(query, "UTF-8");
        HttpResponse<String> response = apiClient.get(endpoint);

        List<User> users = new ArrayList<>();
        if (response.statusCode() == 200) {
            List<String> items = JsonUtil.splitArray(response.body());
            for (String item : items) {
                User user = new User();
                Integer id = JsonUtil.getInt(item, "id");
                user.setId(id != null ? id : 0);
                user.setUsername(JsonUtil.getString(item, "username"));
                user.setFullName(JsonUtil.getString(item, "fullName"));
                user.setEmail(JsonUtil.getString(item, "email"));
                Integer roleId = JsonUtil.getInt(item, "roleId");
                if (roleId != null) user.setRoleId(roleId);
                String roleName = JsonUtil.getString(item, "roleName");
                user.setRoleName(roleName != null ? roleName : "USER");
                String status = JsonUtil.getString(item, "status");
                user.setStatus(status != null ? status : "ACTIVE");
                Long quota = JsonUtil.getLong(item, "storageQuota");
                if (quota != null) user.setStorageQuota(quota);
                Long used = JsonUtil.getLong(item, "usedStorage");
                if (used != null) user.setUsedStorage(used);
                user.setAvatarUrl(JsonUtil.getString(item, "avatarUrl"));
                users.add(user);
            }
        }
        return users;
    }

    // ---- Parse helpers ----

    private List<ActivityLog> parseActivityList(String json) {
        List<ActivityLog> logs = new ArrayList<>();
        List<String> items = JsonUtil.splitArray(json);
        for (String item : items) {
            ActivityLog log = new ActivityLog();
            Integer id = JsonUtil.getInt(item, "id");
            log.setId(id != null ? id : 0);
            log.setUserId(JsonUtil.getInt(item, "userId"));
            String uname = JsonUtil.getString(item, "username");
            log.setUsername(uname != null ? uname : (log.getUserId() != null ? "User #" + log.getUserId() : "System"));
            log.setAction(JsonUtil.getString(item, "action"));
            log.setTargetType(JsonUtil.getString(item, "targetType"));
            log.setTargetId(JsonUtil.getInt(item, "targetId"));
            log.setTargetName(JsonUtil.getString(item, "targetName"));
            log.setDetails(JsonUtil.getString(item, "details"));
            log.setIpAddress(JsonUtil.getString(item, "ipAddress"));
            String tsStr = JsonUtil.getString(item, "timestamp");
            if (tsStr != null && !tsStr.isBlank()) {
                try {
                    log.setTimestamp(java.sql.Timestamp.valueOf(java.time.LocalDateTime.parse(tsStr)));
                } catch (Exception ignored) {}
            }
            logs.add(log);
        }
        return logs;
    }
}
