package com.filemanagement.model;

import java.sql.Timestamp;

public class FileVersion {
    private int id;
    private int fileId;
    private int versionNumber;
    private String storagePath;
    private long fileSize;
    private String checksum;
    private String changeSummary;
    private int createdBy;
    private String createdByName;
    private Timestamp createdAt;

    public FileVersion() {}

    public FileVersion(int fileId, int versionNumber, String storagePath, long fileSize, String checksum, String changeSummary, int createdBy) {
        this.fileId = fileId;
        this.versionNumber = versionNumber;
        this.storagePath = storagePath;
        this.fileSize = fileSize;
        this.checksum = checksum;
        this.changeSummary = changeSummary;
        this.createdBy = createdBy;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getFileId() {
        return fileId;
    }

    public void setFileId(int fileId) {
        this.fileId = fileId;
    }

    public int getVersionNumber() {
        return versionNumber;
    }

    public void setVersionNumber(int versionNumber) {
        this.versionNumber = versionNumber;
    }

    public String getStoragePath() {
        return storagePath;
    }

    public void setStoragePath(String storagePath) {
        this.storagePath = storagePath;
    }

    public long getFileSize() {
        return fileSize;
    }

    public void setFileSize(long fileSize) {
        this.fileSize = fileSize;
    }

    public String getChecksum() {
        return checksum;
    }

    public void setChecksum(String checksum) {
        this.checksum = checksum;
    }

    public String getChangeSummary() {
        return changeSummary;
    }

    public void setChangeSummary(String changeSummary) {
        this.changeSummary = changeSummary;
    }

    public int getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(int createdBy) {
        this.createdBy = createdBy;
    }

    public String getCreatedByName() {
        return createdByName;
    }

    public void setCreatedByName(String createdByName) {
        this.createdByName = createdByName;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    public String getFormattedSize() {
        return User.formatBytes(fileSize);
    }
}
