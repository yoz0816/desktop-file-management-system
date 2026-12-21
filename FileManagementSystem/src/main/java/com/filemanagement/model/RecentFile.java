package com.filemanagement.model;

import java.sql.Timestamp;

/**
 * Model class representing a recently accessed file record.
 */
public class RecentFile {

    private int recentId;
    private int userId;
    private int fileId;
    private String actionType; // OPENED, DOWNLOADED, MODIFIED
    private Timestamp accessedAt;

    // Joined file metadata for display
    private String filename;
    private String storagePath;
    private String fileType;
    private FileCategory fileCategory;
    private long fileSize;
    private String ownerName;

    public RecentFile() {
    }

    public RecentFile(int recentId, int userId, int fileId, String actionType, Timestamp accessedAt) {
        this.recentId = recentId;
        this.userId = userId;
        this.fileId = fileId;
        this.actionType = actionType;
        this.accessedAt = accessedAt;
    }

    public int getRecentId() {
        return recentId;
    }

    public void setRecentId(int recentId) {
        this.recentId = recentId;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    public int getFileId() {
        return fileId;
    }

    public void setFileId(int fileId) {
        this.fileId = fileId;
    }

    public String getActionType() {
        return actionType;
    }

    public void setActionType(String actionType) {
        this.actionType = actionType;
    }

    public Timestamp getAccessedAt() {
        return accessedAt;
    }

    public void setAccessedAt(Timestamp accessedAt) {
        this.accessedAt = accessedAt;
    }

    public String getFilename() {
        return filename;
    }

    public void setFilename(String filename) {
        this.filename = filename;
    }

    public String getStoragePath() {
        return storagePath;
    }

    public void setStoragePath(String storagePath) {
        this.storagePath = storagePath;
    }

    public String getFileType() {
        return fileType;
    }

    public void setFileType(String fileType) {
        this.fileType = fileType;
    }

    public FileCategory getFileCategory() {
        return fileCategory;
    }

    public void setFileCategory(FileCategory fileCategory) {
        this.fileCategory = fileCategory;
    }

    public long getFileSize() {
        return fileSize;
    }

    public void setFileSize(long fileSize) {
        this.fileSize = fileSize;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }

    public String getFormattedSize() {
        return User.formatBytes(fileSize);
    }

    public String getFormattedAction() {
        if (actionType == null) return "ACCESSED";
        return switch (actionType.toUpperCase()) {
            case "OPENED" -> "👁 Previewed";
            case "DOWNLOADED" -> "⬇ Downloaded";
            case "MODIFIED" -> "✏ Modified";
            default -> actionType;
        };
    }

    public String getDisplayName() {
        String icon = "📄  ";
        if (fileCategory != null) {
            icon = switch (fileCategory) {
                case PDF -> "📑  ";
                case DOCUMENTS -> "📄  ";
                case IMAGES -> "🖼️  ";
                case VIDEOS -> "🎥  ";
                case SPREADSHEETS -> "📊  ";
                case OTHER -> "📦  ";
            };
        }
        return icon + (filename != null ? filename : "Unknown File");
    }

    public FileRecord toFileRecord() {
        FileRecord f = new FileRecord();
        f.setId(this.fileId);
        f.setFilename(this.filename);
        f.setStoragePath(this.storagePath);
        f.setFileType(this.fileType);
        f.setFileCategory(this.fileCategory);
        f.setFileSize(this.fileSize);
        f.setOwnerName(this.ownerName);
        return f;
    }
}
