package com.filemanagement.model;

import java.sql.Timestamp;

public class ActivityLog {
    private int id;
    private Integer userId;
    private String username;
    private String action; // LOGIN, LOGOUT, UPLOAD, DOWNLOAD, RENAME, COPY, MOVE, DELETE, RESTORE, SHARE, PERMISSION_CHANGE, USER_MANAGEMENT, BACKUP_CREATE, BACKUP_RESTORE
    private String targetType; // FILE, FOLDER, USER, ROLE, SYSTEM, BACKUP
    private Integer targetId;
    private String targetName;
    private String details;
    private String ipAddress;
    private Timestamp timestamp;

    public ActivityLog() {}

    public ActivityLog(Integer userId, String action, String targetType, Integer targetId, String targetName, String details) {
        this.userId = userId;
        this.action = action;
        this.targetType = targetType;
        this.targetId = targetId;
        this.targetName = targetName;
        this.details = details;
        this.ipAddress = "127.0.0.1";
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getTargetType() {
        return targetType;
    }

    public void setTargetType(String targetType) {
        this.targetType = targetType;
    }

    public Integer getTargetId() {
        return targetId;
    }

    public void setTargetId(Integer targetId) {
        this.targetId = targetId;
    }

    public String getTargetName() {
        return targetName;
    }

    public void setTargetName(String targetName) {
        this.targetName = targetName;
    }

    public String getDetails() {
        return details;
    }

    public void setDetails(String details) {
        this.details = details;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    public Timestamp getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Timestamp timestamp) {
        this.timestamp = timestamp;
    }
}
