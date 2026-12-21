package com.filemanagement.api;

import com.filemanagement.model.Notification;

import java.net.http.HttpResponse;
import java.util.*;

/**
 * Client-side notification service.
 * Replaces NotificationDao with REST API calls.
 */
public class NotificationApiService {

    private final ApiClient apiClient = ApiClient.getInstance();

    /**
     * Get all notifications for the current user.
     */
    public List<Notification> getNotifications() throws Exception {
        HttpResponse<String> response = apiClient.get("/api/notifications");

        if (response.statusCode() != 200) {
            return new ArrayList<>();
        }

        return parseNotificationList(response.body());
    }

    /**
     * Get unread notifications with count.
     */
    public Map<String, Object> getUnreadNotifications() throws Exception {
        HttpResponse<String> response = apiClient.get("/api/notifications/unread");

        Map<String, Object> result = new HashMap<>();
        if (response.statusCode() == 200) {
            String body = response.body();
            Long count = JsonUtil.getLong(body, "count");
            result.put("count", count != null ? count : 0L);

            String notifArray = JsonUtil.getArray(body, "notifications");
            if (notifArray != null) {
                result.put("notifications", parseNotificationList(notifArray));
            } else {
                result.put("notifications", new ArrayList<>());
            }
        }
        return result;
    }

    /**
     * Mark a notification as read.
     */
    public void markAsRead(int notificationId) throws Exception {
        apiClient.put("/api/notifications/" + notificationId + "/read", "{}");
    }

    /**
     * Mark all notifications as read.
     */
    public void markAllAsRead() throws Exception {
        apiClient.put("/api/notifications/read-all", "{}");
    }

    // ---- Parse helpers ----

    private List<Notification> parseNotificationList(String json) {
        List<Notification> notifications = new ArrayList<>();
        List<String> items = JsonUtil.splitArray(json);
        for (String item : items) {
            Notification n = new Notification();
            Integer id = JsonUtil.getInt(item, "id");
            n.setId(id != null ? id : 0);
            n.setTitle(JsonUtil.getString(item, "title"));
            n.setMessage(JsonUtil.getString(item, "message"));
            n.setType(JsonUtil.getString(item, "type"));

            Boolean isRead = JsonUtil.getBoolean(item, "isRead");
            n.setRead(isRead != null && isRead);

            notifications.add(n);
        }
        return notifications;
    }
}
