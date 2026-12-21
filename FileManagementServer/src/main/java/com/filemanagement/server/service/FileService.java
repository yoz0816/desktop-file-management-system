package com.filemanagement.server.service;

import com.filemanagement.server.dto.FileDto;
import com.filemanagement.server.dto.TagDto;
import com.filemanagement.server.entity.*;
import com.filemanagement.server.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * File service handling upload, download, delete, rename, and storage management.
 * Files are stored on the server's disk and metadata in MySQL.
 */
@Service
public class FileService {

    private final FileRepository fileRepository;
    private final FolderRepository folderRepository;
    private final UserRepository userRepository;
    private final ActivityLogRepository activityLogRepository;
    private final TagRepository tagRepository;
    private final TrashRepository trashRepository;
    private final FileVersionRepository fileVersionRepository;
    private final FileShareRepository fileShareRepository;
    private final FilePermissionRepository filePermissionRepository;
    private final NotificationRepository notificationRepository;

    @Value("${file.storage.base-path}")
    private String storageBasePath;

    public FileService(FileRepository fileRepository,
                       FolderRepository folderRepository,
                       UserRepository userRepository,
                       ActivityLogRepository activityLogRepository,
                       TagRepository tagRepository,
                       TrashRepository trashRepository,
                       FileVersionRepository fileVersionRepository,
                       FileShareRepository fileShareRepository,
                       FilePermissionRepository filePermissionRepository,
                       NotificationRepository notificationRepository) {
        this.fileRepository = fileRepository;
        this.folderRepository = folderRepository;
        this.userRepository = userRepository;
        this.activityLogRepository = activityLogRepository;
        this.tagRepository = tagRepository;
        this.trashRepository = trashRepository;
        this.fileVersionRepository = fileVersionRepository;
        this.fileShareRepository = fileShareRepository;
        this.filePermissionRepository = filePermissionRepository;
        this.notificationRepository = notificationRepository;
    }

    /**
     * Upload a file to the server.
     */
    @Transactional
    public FileDto uploadFile(MultipartFile file, Integer folderId, Integer ownerId) throws IOException {
        User owner = userRepository.findById(ownerId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Check storage quota
        long currentUsed = fileRepository.calculateUsedStorage(ownerId);
        if (currentUsed + file.getSize() > owner.getStorageQuota()) {
            throw new RuntimeException("Storage quota exceeded. Used: " + currentUsed +
                    ", Quota: " + owner.getStorageQuota());
        }

        // Determine storage path
        String userDir = storageBasePath + "/" + ownerId;
        Files.createDirectories(Paths.get(userDir));

        String uniqueName = UUID.randomUUID() + "_" + file.getOriginalFilename();
        Path targetPath = Paths.get(userDir, uniqueName);

        // Save file to disk
        Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

        // Calculate checksum
        String checksum = calculateChecksum(targetPath);

        // Determine file category
        String contentType = file.getContentType() != null ? file.getContentType() : "application/octet-stream";
        FileRecord.FileCategory category = categorizeFile(contentType, file.getOriginalFilename());

        // Save metadata to database
        FileRecord record = new FileRecord();
        record.setFilename(file.getOriginalFilename());
        record.setStoragePath(targetPath.toString());
        record.setFileType(contentType);
        record.setFileCategory(category);
        record.setFileSize(file.getSize());
        record.setFolderId(folderId);
        record.setOwnerId(ownerId);
        record.setIsDeleted(false);
        record.setChecksum(checksum);

        FileRecord saved = fileRepository.save(record);

        // Update used storage
        userRepository.updateUsedStorage(ownerId, file.getSize());

        // Log activity
        ActivityLog log = new ActivityLog();
        log.setUserId(ownerId);
        log.setAction(ActivityLog.ActionType.UPLOAD);
        log.setTargetType(ActivityLog.TargetType.FILE);
        log.setTargetId(saved.getId());
        log.setTargetName(saved.getFilename());
        log.setDetails("File uploaded: " + saved.getFilename() + " (" + file.getSize() + " bytes)");
        activityLogRepository.save(log);

        return mapToDto(saved);
    }

    /**
     * Download a file — returns the Path to read from.
     */
    public Path getFilePath(Integer fileId, Integer userId) {
        return getFilePath(fileId, userId, false);
    }

    /**
     * Resolve the file path after enforcing ownership, admin access, or share permissions.
     *
     * @param forPreview true when streaming for in-app view/preview (checks canView);
     *                   false when performing an explicit file download (checks canDownload).
     */
    public Path getFilePath(Integer fileId, Integer userId, boolean forPreview) {
        FileRecord record = fileRepository.findById(fileId)
                .orElseThrow(() -> new RuntimeException("File not found"));

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        boolean isAdmin = user.getRole() != null && "ADMINISTRATOR".equalsIgnoreCase(user.getRole().getName());
        boolean isOwner = record.getOwnerId().equals(userId);

        if (!isOwner && !isAdmin) {
            boolean isShared = fileShareRepository.existsByFileIdAndSharedWithUserIdAndStatus(
                    fileId, userId, FileShare.ShareStatus.ACTIVE);
            if (!isShared) {
                throw new RuntimeException("Access denied");
            }

            FilePermission perm = filePermissionRepository.findByFileIdAndUserId(fileId, userId)
                    .orElse(null);
            if (forPreview) {
                if (perm == null || !Boolean.TRUE.equals(perm.getCanView())) {
                    throw new RuntimeException("View permission denied for this shared file");
                }
            } else {
                if (perm == null || !Boolean.TRUE.equals(perm.getCanDownload())) {
                    throw new RuntimeException("Download permission denied for this shared file");
                }
            }
        }

        Path path = Paths.get(record.getStoragePath());
        if (!Files.exists(path)) {
            throw new RuntimeException("File not found on disk: " + record.getStoragePath());
        }

        return path;
    }

    /**
     * Get file record for download headers.
     */
    public FileRecord getFileRecord(Integer fileId) {
        return fileRepository.findById(fileId)
                .orElseThrow(() -> new RuntimeException("File not found"));
    }

    /**
     * List files in a folder (or root if folderId is null).
     */
    public List<FileDto> listFiles(Integer ownerId, Integer folderId) {
        List<FileRecord> files;
        if (folderId == null) {
            files = fileRepository.findRootFilesByOwnerId(ownerId);
        } else {
            files = fileRepository.findByFolderIdAndOwnerIdAndIsDeletedFalse(folderId, ownerId);
        }
        return files.stream().map(this::mapToDto).collect(Collectors.toList());
    }

    /**
     * Search files by filename.
     */
    public List<FileDto> searchFiles(Integer ownerId, String query) {
        return fileRepository.searchByFilename(ownerId, query)
                .stream().map(this::mapToDto).collect(Collectors.toList());
    }

    /**
     * Filter files by category.
     */
    public List<FileDto> filterByCategory(Integer ownerId, String category) {
        FileRecord.FileCategory cat = FileRecord.FileCategory.valueOf(category.toUpperCase());
        return fileRepository.findByCategory(ownerId, cat)
                .stream().map(this::mapToDto).collect(Collectors.toList());
    }

    /**
     * Rename a file.
     */
    @Transactional
    public FileDto renameFile(Integer fileId, String newName, Integer userId) {
        FileRecord record = fileRepository.findById(fileId)
                .orElseThrow(() -> new RuntimeException("File not found"));

        boolean isOwner = record.getOwnerId().equals(userId);
        boolean canEdit = isOwner || (fileShareRepository.existsByFileIdAndSharedWithUserIdAndStatus(
                        fileId, userId, FileShare.ShareStatus.ACTIVE)
                && filePermissionRepository.findByFileIdAndUserId(fileId, userId)
                        .map(p -> Boolean.TRUE.equals(p.getCanEdit()))
                        .orElse(false));

        if (!canEdit) {
            throw new RuntimeException("Edit permission denied");
        }

        String oldName = record.getFilename();
        record.setFilename(newName);
        FileRecord saved = fileRepository.save(record);

        ActivityLog log = new ActivityLog();
        log.setUserId(userId);
        log.setAction(ActivityLog.ActionType.RENAME);
        log.setTargetType(ActivityLog.TargetType.FILE);
        log.setTargetId(fileId);
        log.setTargetName(newName);
        log.setDetails("Renamed from '" + oldName + "' to '" + newName + "'");
        activityLogRepository.save(log);

        return mapToDto(saved);
    }

    /**
     * Soft-delete a file (move to trash).
     */
    @Transactional
    public void deleteFile(Integer fileId, Integer userId) {
        FileRecord record = fileRepository.findById(fileId)
                .orElseThrow(() -> new RuntimeException("File not found"));

        boolean isOwner = record.getOwnerId().equals(userId);
        boolean canDelete = isOwner || (fileShareRepository.existsByFileIdAndSharedWithUserIdAndStatus(
                        fileId, userId, FileShare.ShareStatus.ACTIVE)
                && filePermissionRepository.findByFileIdAndUserId(fileId, userId)
                        .map(p -> Boolean.TRUE.equals(p.getCanDelete()))
                        .orElse(false));

        if (!canDelete) {
            throw new RuntimeException("Delete permission denied");
        }

        record.setIsDeleted(true);
        fileRepository.save(record);

        // Add to trash
        TrashItem trash = new TrashItem();
        trash.setItemType(TrashItem.ItemType.FILE);
        trash.setItemId(fileId);
        trash.setOriginalName(record.getFilename());
        trash.setOriginalPath(record.getStoragePath());
        trash.setDeletedBy(userId);
        trashRepository.save(trash);

        ActivityLog log = new ActivityLog();
        log.setUserId(userId);
        log.setAction(ActivityLog.ActionType.DELETE);
        log.setTargetType(ActivityLog.TargetType.FILE);
        log.setTargetId(fileId);
        log.setTargetName(record.getFilename());
        log.setDetails("File moved to trash");
        activityLogRepository.save(log);
    }

    /**
     * Restore a file from trash.
     */
    @Transactional
    public FileDto restoreFile(Integer fileId, Integer userId) {
        FileRecord record = fileRepository.findById(fileId)
                .orElseThrow(() -> new RuntimeException("File not found"));

        if (!record.getOwnerId().equals(userId)) {
            throw new RuntimeException("Access denied");
        }

        record.setIsDeleted(false);
        FileRecord saved = fileRepository.save(record);

        // Remove from trash
        trashRepository.findByItemTypeAndItemId(TrashItem.ItemType.FILE, fileId)
                .ifPresent(trashRepository::delete);

        ActivityLog log = new ActivityLog();
        log.setUserId(userId);
        log.setAction(ActivityLog.ActionType.RESTORE);
        log.setTargetType(ActivityLog.TargetType.FILE);
        log.setTargetId(fileId);
        log.setTargetName(record.getFilename());
        log.setDetails("File restored from trash");
        activityLogRepository.save(log);

        return mapToDto(saved);
    }

    /**
     * Get storage stats for a user.
     */
    public Map<String, Object> getStorageStats(Integer userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Map<String, Object> stats = new HashMap<>();
        stats.put("usedStorage", fileRepository.calculateUsedStorage(userId));
        stats.put("storageQuota", user.getStorageQuota());
        stats.put("fileCount", fileRepository.countByOwner(userId));
        stats.put("folderCount", folderRepository.countByOwner(userId));
        return stats;
    }

    // ---- Helper methods ----

    private FileDto mapToDto(FileRecord record) {
        FileDto dto = new FileDto();
        dto.setId(record.getId());
        dto.setFilename(record.getFilename());
        dto.setFileType(record.getFileType());
        dto.setFileCategory(record.getFileCategory().name());
        dto.setFileSize(record.getFileSize());
        dto.setFolderId(record.getFolderId());
        dto.setOwnerId(record.getOwnerId());
        dto.setChecksum(record.getChecksum());
        dto.setExpiresAt(record.getExpiresAt());
        dto.setCreatedAt(record.getCreatedAt());
        dto.setUpdatedAt(record.getUpdatedAt());

        // Map tags
        if (record.getTags() != null && !record.getTags().isEmpty()) {
            dto.setTags(record.getTags().stream()
                    .map(t -> new TagDto(t.getTagId(), t.getName(), t.getColor()))
                    .collect(Collectors.toList()));
        }

        return dto;
    }

    private FileRecord.FileCategory categorizeFile(String contentType, String filename) {
        if (contentType == null) contentType = "";
        String lower = contentType.toLowerCase();
        String ext = filename != null && filename.contains(".")
                ? filename.substring(filename.lastIndexOf(".") + 1).toLowerCase() : "";

        if (lower.startsWith("image/") || ext.matches("png|jpe?g|gif|bmp|webp|svg"))
            return FileRecord.FileCategory.IMAGES;
        if (lower.startsWith("video/") || ext.matches("mp4|mkv|avi|mov|wmv|flv|webm"))
            return FileRecord.FileCategory.VIDEOS;
        if (lower.equals("application/pdf") || ext.equals("pdf")) return FileRecord.FileCategory.PDF;
        if (ext.matches("xlsx?|csv|ods") || lower.contains("spreadsheet"))
            return FileRecord.FileCategory.SPREADSHEETS;
        if (ext.matches("docx?|txt|rtf|odt|md") || lower.contains("document") || lower.startsWith("text/"))
            return FileRecord.FileCategory.DOCUMENTS;
        return FileRecord.FileCategory.OTHER;
    }

    /**
     * Set or clear automatic expiration date/time on a file.
     * Expired files are automatically moved to Trash by the scheduler.
     */
    @Transactional
    public FileDto setExpiration(Integer fileId, LocalDateTime expiresAt, Integer userId) {
        FileRecord record = fileRepository.findById(fileId)
                .orElseThrow(() -> new RuntimeException("File not found"));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        boolean isAdmin = user.getRole() != null && "ADMINISTRATOR".equalsIgnoreCase(user.getRole().getName());
        boolean isOwner = record.getOwnerId().equals(userId);
        boolean canEdit = isOwner || isAdmin || (fileShareRepository.existsByFileIdAndSharedWithUserIdAndStatus(
                        fileId, userId, FileShare.ShareStatus.ACTIVE)
                && filePermissionRepository.findByFileIdAndUserId(fileId, userId)
                        .map(p -> Boolean.TRUE.equals(p.getCanEdit()))
                        .orElse(false));

        if (!canEdit) {
            throw new RuntimeException("Permission denied to modify file expiration");
        }

        record.setExpiresAt(expiresAt);
        FileRecord saved = fileRepository.save(record);

        ActivityLog log = new ActivityLog();
        log.setUserId(userId);
        log.setAction(ActivityLog.ActionType.PERMISSION_CHANGE);
        log.setTargetType(ActivityLog.TargetType.FILE);
        log.setTargetId(fileId);
        log.setTargetName(record.getFilename());
        log.setDetails(expiresAt != null
                ? "Auto-archive expiration set to " + expiresAt
                : "Auto-archive expiration cleared");
        activityLogRepository.save(log);

        return mapToDto(saved);
    }

    /**
     * Periodically moves expired files into Trash and notifies their owners.
     */
    @Scheduled(fixedRate = 60000)
    @Transactional
    public int archiveExpiredFiles() {
        List<FileRecord> expired = fileRepository.findExpiredActiveFiles(LocalDateTime.now());
        if (expired.isEmpty()) return 0;

        int count = 0;
        for (FileRecord record : expired) {
            record.setIsDeleted(true);
            fileRepository.save(record);

            TrashItem trash = new TrashItem();
            trash.setItemType(TrashItem.ItemType.FILE);
            trash.setItemId(record.getId());
            trash.setOriginalName(record.getFilename());
            trash.setOriginalPath(record.getStoragePath());
            trash.setDeletedBy(record.getOwnerId());
            trashRepository.save(trash);

            ActivityLog log = new ActivityLog();
            log.setUserId(record.getOwnerId());
            log.setAction(ActivityLog.ActionType.DELETE);
            log.setTargetType(ActivityLog.TargetType.FILE);
            log.setTargetId(record.getId());
            log.setTargetName(record.getFilename());
            log.setDetails("Auto-archived expired file to Trash (expired at " + record.getExpiresAt() + ")");
            activityLogRepository.save(log);

            Notification notif = new Notification(
                    record.getOwnerId(),
                    "⏳ File Expired & Archived",
                    "Temporary file '" + record.getFilename() + "' reached its expiration date and was moved to Trash.",
                    Notification.NotificationType.SYSTEM
            );
            notificationRepository.save(notif);
            count++;
        }
        return count;
    }

    private String calculateChecksum(Path filePath) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = Files.readAllBytes(filePath);
            byte[] hash = digest.digest(bytes);
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }
}
