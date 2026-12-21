package com.filemanagement.service;

import com.filemanagement.dao.ActivityLogDao;
import com.filemanagement.dao.FileDao;
import com.filemanagement.dao.FileVersionDao;
import com.filemanagement.dao.UserDao;
import com.filemanagement.model.ActivityLog;
import com.filemanagement.model.FileRecord;
import com.filemanagement.model.FileVersion;
import com.filemanagement.model.User;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.sql.SQLException;
import java.util.List;

public class FileVersionService {

    private final FileVersionDao versionDao = new FileVersionDao();
    private final FileDao fileDao = new FileDao();
    private final UserDao userDao = new UserDao();
    private final ActivityLogDao activityLogDao = new ActivityLogDao();

    /**
     * Upload a new revision of an existing file.
     * Archives the current version into file_versions and promotes the new file as current.
     */
    public FileVersion uploadNewVersion(FileRecord existingFile, File newSourceFile, String changeSummary, User user) throws Exception {
        if (newSourceFile == null || !newSourceFile.exists()) {
            throw new IllegalArgumentException("New file does not exist.");
        }

        // 1. Calculate current version number to archive
        int currentLatest = versionDao.getLatestVersionNumber(existingFile.getId());
        int newVersionNumber = currentLatest + 1;

        // 2. Snapshot current active file into version archive
        Path currentActivePath = Paths.get(existingFile.getStoragePath());
        String archivePathStr = existingFile.getStoragePath() + ".v" + newVersionNumber;
        Path archiveDestination = Paths.get(archivePathStr);

        if (Files.exists(currentActivePath)) {
            Files.copy(currentActivePath, archiveDestination, StandardCopyOption.REPLACE_EXISTING);
        }

        FileVersion archivedVersion = new FileVersion(
            existingFile.getId(),
            newVersionNumber,
            archivePathStr,
            existingFile.getFileSize(),
            existingFile.getChecksum(),
            changeSummary != null && !changeSummary.trim().isEmpty() ? changeSummary : "Revision #" + newVersionNumber,
            user.getId()
        );
        versionDao.createVersion(archivedVersion);

        // 3. Replace active file with new source file
        long newSize = newSourceFile.length();
        long sizeDifference = newSize - existingFile.getFileSize();

        if (user.getUsedStorage() + sizeDifference > user.getStorageQuota()) {
            throw new IllegalStateException("Storage quota exceeded! Cannot upload new revision.");
        }

        Files.copy(newSourceFile.toPath(), currentActivePath, StandardCopyOption.REPLACE_EXISTING);
        String newChecksum = FileStorageService.calculateChecksum(currentActivePath.toFile());

        // 4. Update file record in DB
        existingFile.setFileSize(newSize);
        existingFile.setChecksum(newChecksum);
        
        // Update user storage
        userDao.adjustUsedStorage(existingFile.getOwnerId(), sizeDifference);
        if (user.getId() == existingFile.getOwnerId()) {
            user.setUsedStorage(user.getUsedStorage() + sizeDifference);
        }

        // 5. Audit log
        activityLogDao.log(new ActivityLog(
            user.getId(), "UPLOAD", "FILE", existingFile.getId(), existingFile.getFilename(),
            "Uploaded revision v" + (newVersionNumber + 1) + ": " + changeSummary
        ));

        // 6. Notify owner if uploaded by someone else
        if (user.getId() != existingFile.getOwnerId()) {
            new NotificationService().sendNotification(
                existingFile.getOwnerId(),
                "New File Version Uploaded",
                user.getFullName() + " uploaded a new revision for '" + existingFile.getFilename() + "'",
                "SYSTEM"
            );
        }

        return archivedVersion;
    }

    /**
     * Revert active file to a historical revision.
     */
    public boolean revertToVersion(FileRecord activeFile, FileVersion targetVersion, User user) throws Exception {
        Path versionPath = Paths.get(targetVersion.getStoragePath());
        if (!Files.exists(versionPath)) {
            throw new IllegalStateException("Version archive file not found: " + targetVersion.getStoragePath());
        }

        Path activePath = Paths.get(activeFile.getStoragePath());
        Files.copy(versionPath, activePath, StandardCopyOption.REPLACE_EXISTING);

        long sizeDiff = targetVersion.getFileSize() - activeFile.getFileSize();
        activeFile.setFileSize(targetVersion.getFileSize());
        activeFile.setChecksum(targetVersion.getChecksum());

        userDao.adjustUsedStorage(activeFile.getOwnerId(), sizeDiff);
        if (user.getId() == activeFile.getOwnerId()) {
            user.setUsedStorage(user.getUsedStorage() + sizeDiff);
        }

        activityLogDao.log(new ActivityLog(
            user.getId(), "RESTORE", "FILE", activeFile.getId(), activeFile.getFilename(),
            "Reverted file to revision v" + targetVersion.getVersionNumber()
        ));

        return true;
    }

    public List<FileVersion> getVersionHistory(int fileId) throws SQLException {
        return versionDao.findByFileId(fileId);
    }
}
