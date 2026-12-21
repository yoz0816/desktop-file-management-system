package com.filemanagement.server.controller;

import com.filemanagement.server.dto.ApiResponse;
import com.filemanagement.server.entity.Notification;
import com.filemanagement.server.entity.User;
import com.filemanagement.server.repository.NotificationRepository;
import com.filemanagement.server.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * REST controller for notification operations.
 */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationController(NotificationRepository notificationRepository,
                                  UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    /**
     * GET /api/notifications
     * Get all notifications for the current user.
     */
    @GetMapping
    public ResponseEntity<?> getNotifications(Authentication authentication) {
        Integer userId = getUserId(authentication);
        List<Notification> notifications = notificationRepository
                .findByUserIdOrderByCreatedAtDesc(userId);
        return ResponseEntity.ok(notifications);
    }

    /**
     * GET /api/notifications/unread
     * Get unread notifications.
     */
    @GetMapping("/unread")
    public ResponseEntity<?> getUnreadNotifications(Authentication authentication) {
        Integer userId = getUserId(authentication);
        List<Notification> unread = notificationRepository
                .findByUserIdAndIsReadFalseOrderByCreatedAtDesc(userId);
        Long count = notificationRepository.countByUserIdAndIsReadFalse(userId);

        Map<String, Object> result = new HashMap<>();
        result.put("count", count);
        result.put("notifications", unread);
        return ResponseEntity.ok(result);
    }

    /**
     * PUT /api/notifications/{id}/read
     * Mark a notification as read.
     */
    @PutMapping("/{id}/read")
    @Transactional
    public ResponseEntity<?> markAsRead(@PathVariable Integer id) {
        notificationRepository.markAsRead(id);
        return ResponseEntity.ok(ApiResponse.ok("Notification marked as read"));
    }

    /**
     * PUT /api/notifications/read-all
     * Mark all notifications as read.
     */
    @PutMapping("/read-all")
    @Transactional
    public ResponseEntity<?> markAllAsRead(Authentication authentication) {
        Integer userId = getUserId(authentication);
        notificationRepository.markAllAsRead(userId);
        return ResponseEntity.ok(ApiResponse.ok("All notifications marked as read"));
    }

    private Integer getUserId(Authentication authentication) {
        String username = authentication.getName();
        return userRepository.findByUsername(username)
                .map(User::getId)
                .orElseThrow(() -> new RuntimeException("User not found: " + username));
    }
}
