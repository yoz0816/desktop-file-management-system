package com.filemanagement.server.service;

import com.filemanagement.server.entity.Notification;
import com.filemanagement.server.entity.Notification.NotificationType;
import com.filemanagement.server.repository.NotificationRepository;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Service for managing notifications — both persistent (DB) and real-time (WebSocket push).
 */
@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public NotificationService(NotificationRepository notificationRepository,
                                SimpMessagingTemplate messagingTemplate) {
        this.notificationRepository = notificationRepository;
        this.messagingTemplate = messagingTemplate;
    }

    /**
     * Get all notifications for a user.
     */
    public List<Notification> getUserNotifications(Integer userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    /**
     * Get unread notifications for a user.
     */
    public List<Notification> getUnreadNotifications(Integer userId) {
        return notificationRepository.findByUserIdAndIsReadFalseOrderByCreatedAtDesc(userId);
    }

    /**
     * Count unread notifications.
     */
    public long countUnread(Integer userId) {
        return notificationRepository.countByUserIdAndIsReadFalse(userId);
    }

    /**
     * Mark a notification as read.
     */
    public void markAsRead(Integer notificationId) {
        notificationRepository.findById(notificationId).ifPresent(n -> {
            n.setIsRead(true);
            notificationRepository.save(n);
        });
    }

    /**
     * Mark all notifications as read for a user.
     */
    public void markAllAsRead(Integer userId) {
        List<Notification> unread = getUnreadNotifications(userId);
        unread.forEach(n -> n.setIsRead(true));
        notificationRepository.saveAll(unread);
    }

    /**
     * Create and persist a notification, then push it via WebSocket.
     */
    public Notification createAndPush(Integer userId, String title, String message, NotificationType type) {
        Notification notification = new Notification(userId, title, message, type);
        notification.setCreatedAt(LocalDateTime.now());
        notification = notificationRepository.save(notification);

        // Push to the user's private WebSocket channel
        pushToUser(userId, notification);

        return notification;
    }

    /**
     * Push a notification to a specific user via WebSocket STOMP.
     */
    public void pushToUser(Integer userId, Notification notification) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("id", notification.getId());
        payload.put("title", notification.getTitle());
        payload.put("type", notification.getType().name());
        payload.put("message", notification.getMessage());
        payload.put("createdAt", notification.getCreatedAt().toString());
        payload.put("isRead", notification.getIsRead());

        messagingTemplate.convertAndSend("/topic/notifications/" + userId, payload);
    }

    /**
     * Broadcast a system-wide message to all connected users.
     */
    public void broadcastSystemMessage(String message) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("type", "SYSTEM");
        payload.put("title", "System Notice");
        payload.put("message", message);
        payload.put("createdAt", LocalDateTime.now().toString());

        messagingTemplate.convertAndSend("/topic/system", payload);
    }

    /**
     * Send a file-sharing notification.
     */
    public void notifyFileShared(Integer toUserId, String fromUsername, String fileName) {
        String title = "File Shared";
        String message = fromUsername + " shared \"" + fileName + "\" with you";
        createAndPush(toUserId, title, message, NotificationType.SHARE);
    }

    /**
     * Send a permission change notification.
     */
    public void notifyPermissionChanged(Integer toUserId, String byUsername, String fileName, String permission) {
        String title = "Permission Updated";
        String message = byUsername + " changed your permission to \"" + permission + "\" on \"" + fileName + "\"";
        createAndPush(toUserId, title, message, NotificationType.PERMISSION);
    }

    /**
     * Delete a notification.
     */
    public void deleteNotification(Integer notificationId) {
        notificationRepository.deleteById(notificationId);
    }
}
