package com.filemanagement.api;

import com.filemanagement.model.User;
import com.filemanagement.service.SessionManager;

import java.io.File;
import java.net.http.HttpResponse;

/**
 * Client-side authentication service.
 * Replaces the direct-JDBC AuthService with REST API calls.
 */
public class AuthApiService {

    private final ApiClient apiClient = ApiClient.getInstance();

    /**
     * Login via REST API. Returns the authenticated User object.
     * The JWT token is stored in ApiClient for subsequent requests.
     */
    public User login(String username, String password) throws Exception {
        String json = JsonUtil.toJson("username", username, "password", password);
        HttpResponse<String> response = apiClient.post("/api/auth/login", json);

        if (response.statusCode() != 200) {
            String errorMsg = JsonUtil.getString(response.body(), "message");
            throw new IllegalArgumentException(errorMsg != null ? errorMsg : "Login failed");
        }

        String body = response.body();

        // Extract JWT token
        String token = JsonUtil.getString(body, "token");
        if (token == null || token.isEmpty()) {
            throw new RuntimeException("No token received from server");
        }
        apiClient.setJwtToken(token);

        // Extract user profile from nested "user" object
        String userJson = JsonUtil.getObject(body, "user");
        if (userJson == null) {
            throw new RuntimeException("No user profile in response");
        }

        return parseUserFromJson(userJson);
    }

    /**
     * Register a new user via REST API.
     */
    public boolean register(String username, String email, String password, String fullName) throws Exception {
        String json = JsonUtil.toJson(
                "username", username,
                "email", email,
                "password", password,
                "fullName", fullName
        );
        HttpResponse<String> response = apiClient.post("/api/auth/register", json);

        if (response.statusCode() != 200) {
            String errorMsg = JsonUtil.getString(response.body(), "message");
            throw new IllegalArgumentException(errorMsg != null ? errorMsg : "Registration failed");
        }

        return JsonUtil.isSuccess(response.body());
    }

    /**
     * Logout — clear the JWT token.
     */
    public void logout() {
        apiClient.clearToken();
        SessionManager.getInstance().logout();
    }

    /**
     * Get current user profile from server.
     */
    public User getCurrentUser() throws Exception {
        HttpResponse<String> response = apiClient.get("/api/users/me");

        if (response.statusCode() != 200) {
            throw new RuntimeException("Failed to get user profile");
        }

        return parseUserFromJson(response.body());
    }

    /**
     * Change password via REST API.
     */
    public void changePassword(String currentPassword, String newPassword) throws Exception {
        String json = JsonUtil.toJson(
                "currentPassword", currentPassword,
                "newPassword", newPassword
        );
        HttpResponse<String> response = apiClient.put("/api/users/me/password", json);

        if (response.statusCode() != 200) {
            String errorMsg = JsonUtil.getString(response.body(), "message");
            throw new RuntimeException(errorMsg != null ? errorMsg : "Password change failed");
        }
    }

    /**
     * Upload a profile photo for the current user.
     * Returns the updated User with the new avatarUrl.
     */
    public User uploadMyAvatar(File imageFile) throws Exception {
        HttpResponse<String> response = apiClient.uploadFile(
                "/api/users/me/avatar", imageFile.toPath(), java.util.Map.of("file", imageFile.getName()));
        if (response.statusCode() != 200) {
            String errorMsg = JsonUtil.getString(response.body(), "message");
            throw new RuntimeException(errorMsg != null ? errorMsg : "Avatar upload failed");
        }
        String data = JsonUtil.getObject(response.body(), "data");
        return data != null ? parseUserFromJson(data) : parseUserFromJson(response.body());
    }

    /**
     * Admin uploads a profile photo for a specific user by ID.
     */
    public User uploadAvatarForUser(int userId, File imageFile) throws Exception {
        HttpResponse<String> response = apiClient.uploadFile(
                "/api/users/" + userId + "/avatar", imageFile.toPath(), java.util.Map.of("file", imageFile.getName()));
        if (response.statusCode() != 200) {
            String errorMsg = JsonUtil.getString(response.body(), "message");
            throw new RuntimeException(errorMsg != null ? errorMsg : "Avatar upload failed");
        }
        String data = JsonUtil.getObject(response.body(), "data");
        return data != null ? parseUserFromJson(data) : parseUserFromJson(response.body());
    }

    /**
     * Remove current user's profile photo.
     */
    public void removeMyAvatar() throws Exception {
        HttpResponse<String> response = apiClient.delete("/api/users/me/avatar");
        if (response.statusCode() != 200) {
            String errorMsg = JsonUtil.getString(response.body(), "message");
            throw new RuntimeException(errorMsg != null ? errorMsg : "Failed to remove avatar");
        }
    }

    /**
     * Admin updates a user's status (ACTIVE, SUSPENDED, INACTIVE) via REST API.
     */
    public void updateUserStatus(int userId, String status) throws Exception {
        String json = JsonUtil.toJson("status", status);
        HttpResponse<String> response = apiClient.put("/api/users/" + userId + "/status", json);
        if (response.statusCode() != 200) {
            String errorMsg = JsonUtil.getString(response.body(), "message");
            throw new RuntimeException(errorMsg != null ? errorMsg : "Failed to update user status");
        }
    }

    /**
     * Download an avatar image bytes securely using the authenticated ApiClient.
     */
    public byte[] fetchAvatarBytes(String avatarUrl) throws Exception {
        if (avatarUrl == null || avatarUrl.isBlank()) {
            return null;
        }
        HttpResponse<java.io.InputStream> response = apiClient.downloadFile(avatarUrl);
        if (response.statusCode() == 200 && response.body() != null) {
            try (java.io.InputStream is = response.body()) {
                return is.readAllBytes();
            }
        }
        return null;
    }

    /**
     * Parse a User object from JSON response.
     */
    private User parseUserFromJson(String json) {
        User user = new User();
        user.setId(JsonUtil.getInt(json, "id") != null ? JsonUtil.getInt(json, "id") : 0);
        user.setUsername(JsonUtil.getString(json, "username"));
        user.setEmail(JsonUtil.getString(json, "email"));
        user.setFullName(JsonUtil.getString(json, "fullName"));
        user.setRoleId(JsonUtil.getInt(json, "roleId") != null ? JsonUtil.getInt(json, "roleId") : 3);

        String roleName = JsonUtil.getString(json, "roleName");
        user.setRoleName(roleName != null ? roleName : "USER");

        user.setStatus(JsonUtil.getString(json, "status") != null
                ? JsonUtil.getString(json, "status") : "ACTIVE");

        Long quota = JsonUtil.getLong(json, "storageQuota");
        user.setStorageQuota(quota != null ? quota : 1073741824L);

        Long used = JsonUtil.getLong(json, "usedStorage");
        user.setUsedStorage(used != null ? used : 0L);

        user.setAvatarUrl(JsonUtil.getString(json, "avatarUrl"));

        return user;
    }
}
