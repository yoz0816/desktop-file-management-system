package com.filemanagement.service;

import com.filemanagement.dao.NotificationDao;
import com.filemanagement.model.Notification;

import java.sql.SQLException;
import java.util.List;

public class NotificationService {

    private final NotificationDao notificationDao = new NotificationDao();

    public void sendNotification(int userId, String title, String message, String type) {
        try {
            Notification notif = new Notification(userId, title, message, type);
            notificationDao.createNotification(notif);
        } catch (SQLException e) {
            System.err.println("Failed to save notification: " + e.getMessage());
        }
    }

    public List<Notification> getUserNotifications(int userId) throws SQLException {
        return notificationDao.findByUser(userId);
    }

    public int getUnreadCount(int userId) {
        try {
            return notificationDao.getUnreadCount(userId);
        } catch (SQLException e) {
            return 0;
        }
    }

    public void markAllAsRead(int userId) {
        try {
            notificationDao.markAllAsRead(userId);
        } catch (SQLException e) {
            System.err.println("Failed to mark notifications read: " + e.getMessage());
        }
    }
}
