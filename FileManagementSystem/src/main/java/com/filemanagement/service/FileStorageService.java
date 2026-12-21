package com.filemanagement.service;

import com.filemanagement.dao.ActivityLogDao;
import com.filemanagement.dao.FileDao;
import com.filemanagement.dao.TrashDao;
import com.filemanagement.dao.UserDao;
import com.filemanagement.model.ActivityLog;
import com.filemanagement.model.FileCategory;
import com.filemanagement.model.FileRecord;
import com.filemanagement.model.TrashItem;
import com.filemanagement.model.User;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.sql.SQLException;

public class FileStorageService {

    private final FileDao fileDao = new FileDao();
    private final UserDao userDao = new UserDao();
    private final TrashDao trashDao = new TrashDao();
    private final ActivityLogDao activityLogDao = new ActivityLogDao();

    /**
     * Upload an existing physical file from user's system into the project repository.
     */
    public FileRecord uploadFile(File sourceFile, Integer targetFolderId, User user) throws Exception {
        if (sourceFile == null || !sourceFile.exists()) {
            throw new IllegalArgumentException("Source file does not exist.");
        }

        // When connected to Spring Boot server, upload via multipart REST API
        if (com.filemanagement.api.ApiClient.getInstance().isAuthenticated()) {
            return new com.filemanagement.api.FileApiService().uploadFile(sourceFile.toPath(), targetFolderId);
        }

        long fileSize = sourceFile.length();
        if (user.getUsedStorage() + fileSize > user.getStorageQuota()) {
            throw new IllegalStateException("Storage quota exceeded! Available: " + 
                User.formatBytes(user.getStorageQuota() - user.getUsedStorage()) + 
                ", Required: " + User.formatBytes(fileSize));
        }

        String filename = sourceFile.getName();
        String extension = "";
        int dot = filename.lastIndexOf(".");
        if (dot >= 0) {
            extension = filename.substring(dot + 1);
        }

        FileCategory category = FileCategory.fromExtension(extension);
        String categoryDir = category.getFolderPath();
        Path categoryDirPath = Paths.get(categoryDir);
        if (!Files.exists(categoryDirPath)) {
            Files.createDirectories(categoryDirPath);
        }

        // Generate safe unique storage name to avoid collision while preserving original name in metadata
        String safeStorageName = System.currentTimeMillis() + "_" + filename.replaceAll("[^a-zA-Z0-9._-]", "_");
        Path destination = categoryDirPath.resolve(safeStorageName);

        // Copy file to storage
        Files.copy(sourceFile.toPath(), destination, StandardCopyOption.REPLACE_EXISTING);

        // Calculate SHA-256 Checksum
        String checksum = calculateChecksum(destination.toFile());

        // Probe mime type
        String mimeType = Files.probeContentType(sourceFile.toPath());
        if (mimeType == null) {
            mimeType = "application/octet-stream";
        }

        // Create Database Record
        FileRecord record = new FileRecord();
        record.setFilename(filename);
        record.setStoragePath(destination.toString().replace("\\", "/"));
        record.setFileType(mimeType);
        record.setFileCategory(category);
        record.setFileSize(fileSize);
        record.setFolderId(targetFolderId);
        record.setOwnerId(user.getId());
        record.setChecksum(checksum);

        boolean created = fileDao.createFile(record);
        if (!created) {
            Files.deleteIfExists(destination);
            throw new SQLException("Failed to record uploaded file in database.");
        }

        // Adjust user storage
        userDao.adjustUsedStorage(user.getId(), fileSize);
        user.setUsedStorage(user.getUsedStorage() + fileSize);

        // Audit Log
        activityLogDao.log(new ActivityLog(
            user.getId(), "UPLOAD", "FILE", record.getId(), filename,
            "Uploaded file (" + record.getFormattedSize() + ") to " + category.getDisplayName()
        ));

        return record;
    }

    /**
     * Download / export file to a selected destination.
     */
    public void downloadFile(FileRecord fileRecord, File targetDestination, User user) throws Exception {
        if (com.filemanagement.api.ApiClient.getInstance().isAuthenticated()) {
            new com.filemanagement.api.FileApiService().downloadFile(fileRecord.getId(), targetDestination.toPath());
            return;
        }

        Path sourcePath = Paths.get(fileRecord.getStoragePath());
        if (!Files.exists(sourcePath)) {
            throw new IOException("File not found on storage disk: " + fileRecord.getStoragePath());
        }

        Files.copy(sourcePath, targetDestination.toPath(), StandardCopyOption.REPLACE_EXISTING);

        // Audit Log
        activityLogDao.log(new ActivityLog(
            user.getId(), "DOWNLOAD", "FILE", fileRecord.getId(), fileRecord.getFilename(),
            "Downloaded file to " + targetDestination.getAbsolutePath()
        ));
    }

    /**
     * Soft delete file into Trash.
     */
    public boolean moveToTrash(FileRecord fileRecord, User user) throws Exception {
        if (com.filemanagement.api.ApiClient.getInstance().isAuthenticated()) {
            new com.filemanagement.api.FileApiService().deleteFile(fileRecord.getId());
            return true;
        }

        boolean deleted = fileDao.softDeleteFile(fileRecord.getId());
        if (deleted) {
            trashDao.addToTrash(new TrashItem(
                "FILE", fileRecord.getId(), fileRecord.getFilename(), 
                fileRecord.getFolderName() != null ? "/" + fileRecord.getFolderName() : "/", user.getId()
            ));

            activityLogDao.log(new ActivityLog(
                user.getId(), "DELETE", "FILE", fileRecord.getId(), fileRecord.getFilename(), "Moved file to trash"
            ));
        }
        return deleted;
    }

    /**
     * Restore file from Trash.
     */
    public boolean restoreFile(int trashId, int fileId, User user) throws Exception {
        boolean restored = fileDao.restoreFile(fileId);
        if (restored) {
            trashDao.removeFromTrash(trashId);
            activityLogDao.log(new ActivityLog(
                user.getId(), "RESTORE", "FILE", fileId, "File #" + fileId, "Restored file from trash"
            ));
        }
        return restored;
    }

    /**
     * Permanently delete file from DB and disk.
     */
    public boolean deletePermanently(int trashId, FileRecord fileRecord, User user) throws Exception {
        // Delete physical file
        Path path = Paths.get(fileRecord.getStoragePath());
        Files.deleteIfExists(path);

        // Reduce user storage
        userDao.adjustUsedStorage(fileRecord.getOwnerId(), -fileRecord.getFileSize());
        if (user.getId() == fileRecord.getOwnerId()) {
            user.setUsedStorage(Math.max(0, user.getUsedStorage() - fileRecord.getFileSize()));
        }

        // Delete from DB
        trashDao.removeFromTrash(trashId);
        boolean deleted = fileDao.deletePermanent(fileRecord.getId());

        activityLogDao.log(new ActivityLog(
            user.getId(), "DELETE", "FILE", fileRecord.getId(), fileRecord.getFilename(), "Permanently deleted file"
        ));

        return deleted;
    }

    /**
     * Rename file.
     */
    public boolean renameFile(FileRecord fileRecord, String newName, User user) throws Exception {
        if (com.filemanagement.api.ApiClient.getInstance().isAuthenticated()) {
            new com.filemanagement.api.FileApiService().renameFile(fileRecord.getId(), newName);
            fileRecord.setFilename(newName);
            return true;
        }
        boolean updated = fileDao.renameFile(fileRecord.getId(), newName);
        if (updated) {
            activityLogDao.log(new ActivityLog(
                user.getId(), "RENAME", "FILE", fileRecord.getId(), newName, "Renamed file from " + fileRecord.getFilename()
            ));
            fileRecord.setFilename(newName);
        }
        return updated;
    }

    /**
     * Compute SHA-256 Checksum.
     */
    public static String calculateChecksum(File file) {
        try (FileInputStream fis = new FileInputStream(file)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[8192];
            int read;
            while ((read = fis.read(buffer)) != -1) {
                digest.update(buffer, 0, read);
            }
            byte[] hashBytes = digest.digest();
            StringBuilder sb = new StringBuilder();
            for (byte b : hashBytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }
}
