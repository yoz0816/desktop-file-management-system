package com.filemanagement.server.service;

import com.filemanagement.server.dto.ShareRequest;
import com.filemanagement.server.entity.*;
import com.filemanagement.server.repository.*;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Sharing service handling file sharing between users with permissions.
 */
@Service
public class SharingService {

    private final FileShareRepository fileShareRepository;
    private final FilePermissionRepository filePermissionRepository;
    private final FileRepository fileRepository;
    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;
    private final ActivityLogRepository activityLogRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public SharingService(FileShareRepository fileShareRepository,
                          FilePermissionRepository filePermissionRepository,
                          FileRepository fileRepository,
                          UserRepository userRepository,
                          NotificationRepository notificationRepository,
                          ActivityLogRepository activityLogRepository,
                          SimpMessagingTemplate messagingTemplate) {
        this.fileShareRepository = fileShareRepository;
        this.filePermissionRepository = filePermissionRepository;
        this.fileRepository = fileRepository;
        this.userRepository = userRepository;
        this.notificationRepository = notificationRepository;
        this.activityLogRepository = activityLogRepository;
        this.messagingTemplate = messagingTemplate;
    }

    /**
     * Share a file with another user.
     */
    @Transactional
    public Map<String, Object> shareFile(ShareRequest request, Integer sharerUserId) {
        // Validate file
        FileRecord file = fileRepository.findById(request.getFileId())
                .orElseThrow(() -> new RuntimeException("File not found"));

        boolean isOwner = file.getOwnerId().equals(sharerUserId);
        boolean canReshare = fileShareRepository.existsByFileIdAndSharedWithUserIdAndStatus(
                        request.getFileId(), sharerUserId, FileShare.ShareStatus.ACTIVE)
                && filePermissionRepository.findByFileIdAndUserId(request.getFileId(), sharerUserId)
                        .map(p -> Boolean.TRUE.equals(p.getCanShare()))
                        .orElse(false);

        if (!isOwner && !canReshare) {
            throw new RuntimeException("You do not have permission to share this file");
        }

        // Find target user
        User targetUser = userRepository.findByUsername(request.getTargetUsername())
                .orElseThrow(() -> new RuntimeException("User '" + request.getTargetUsername() + "' not found"));

        if (targetUser.getId().equals(sharerUserId)) {
            throw new RuntimeException("Cannot share a file with yourself");
        }

        // Check if already shared
        if (fileShareRepository.existsByFileIdAndSharedWithUserIdAndStatus(
                request.getFileId(), targetUser.getId(), FileShare.ShareStatus.ACTIVE)) {
            throw new RuntimeException("File is already shared with this user");
        }

        // Create file share record
        FileShare share = new FileShare();
        share.setFileId(request.getFileId());
        share.setSharedByUserId(sharerUserId);
        share.setSharedWithUserId(targetUser.getId());
        share.setStatus(FileShare.ShareStatus.ACTIVE);
        fileShareRepository.save(share);

        // Create or update permissions
        FilePermission perm = filePermissionRepository
                .findByFileIdAndUserId(request.getFileId(), targetUser.getId())
                .orElseGet(FilePermission::new);
        perm.setFileId(request.getFileId());
        perm.setUserId(targetUser.getId());
        perm.setCanView(request.getCanView());
        perm.setCanDownload(request.getCanDownload());
        perm.setCanEdit(request.getCanEdit());
        perm.setCanDelete(request.getCanDelete());
        perm.setCanShare(request.getCanShare());
        perm.setGrantedBy(sharerUserId);
        filePermissionRepository.save(perm);

        // Create notification for target user
        User sharer = userRepository.findById(sharerUserId)
                .orElseThrow(() -> new RuntimeException("Sharer not found"));

        Notification notification = new Notification();
        notification.setUserId(targetUser.getId());
        notification.setTitle("File Shared With You");
        notification.setMessage(sharer.getUsername() + " shared '" + file.getFilename() + "' with you.");
        notification.setType(Notification.NotificationType.SHARE);
        notificationRepository.save(notification);

        // Push real-time notification via WebSocket
        Map<String, Object> wsPayload = new HashMap<>();
        wsPayload.put("type", "FILE_SHARED");
        wsPayload.put("filename", file.getFilename());
        wsPayload.put("sharedBy", sharer.getUsername());
        messagingTemplate.convertAndSendToUser(
                targetUser.getUsername(), "/queue/notifications", wsPayload);

        // Activity log
        ActivityLog log = new ActivityLog();
        log.setUserId(sharerUserId);
        log.setAction(ActivityLog.ActionType.SHARE);
        log.setTargetType(ActivityLog.TargetType.FILE);
        log.setTargetId(request.getFileId());
        log.setTargetName(file.getFilename());
        log.setDetails("Shared with user: " + targetUser.getUsername());
        activityLogRepository.save(log);

        Map<String, Object> result = new HashMap<>();
        result.put("shareId", share.getId());
        result.put("sharedWith", targetUser.getUsername());
        result.put("filename", file.getFilename());
        return result;
    }

    /**
     * Revoke a file share.
     */
    @Transactional
    public void revokeShare(Integer shareId, Integer userId) {
        FileShare share = fileShareRepository.findById(shareId)
                .orElseThrow(() -> new RuntimeException("Share not found"));

        if (!share.getSharedByUserId().equals(userId)) {
            throw new RuntimeException("Only the sharer can revoke");
        }

        share.setStatus(FileShare.ShareStatus.REVOKED);
        fileShareRepository.save(share);

        // Remove permissions
        filePermissionRepository.findByFileIdAndUserId(share.getFileId(), share.getSharedWithUserId())
                .ifPresent(filePermissionRepository::delete);
    }

    /**
     * Get files shared with a user — returns FileDto list including granted permissions.
     */
    public List<com.filemanagement.server.dto.FileDto> getFilesSharedWithUser(Integer userId) {
        List<FileShare> shares = fileShareRepository.findBySharedWithUserIdAndStatus(userId, FileShare.ShareStatus.ACTIVE);
        List<com.filemanagement.server.dto.FileDto> result = new java.util.ArrayList<>();
        for (FileShare share : shares) {
            fileRepository.findById(share.getFileId()).ifPresent(file -> {
                if (!Boolean.TRUE.equals(file.getIsDeleted())) {
                    com.filemanagement.server.dto.FileDto dto = toFileDto(file);
                    filePermissionRepository.findByFileIdAndUserId(file.getId(), userId).ifPresentOrElse(perm -> {
                        dto.setCanView(Boolean.TRUE.equals(perm.getCanView()));
                        dto.setCanDownload(Boolean.TRUE.equals(perm.getCanDownload()));
                        dto.setCanEdit(Boolean.TRUE.equals(perm.getCanEdit()));
                        dto.setCanDelete(Boolean.TRUE.equals(perm.getCanDelete()));
                        dto.setCanShare(Boolean.TRUE.equals(perm.getCanShare()));
                    }, () -> {
                        dto.setCanView(true);
                        dto.setCanDownload(false);
                        dto.setCanEdit(false);
                        dto.setCanDelete(false);
                        dto.setCanShare(false);
                    });
                    result.add(dto);
                }
            });
        }
        return result;
    }

    /**
     * Get files shared by a user — returns FileDto list.
     */
    public List<com.filemanagement.server.dto.FileDto> getFilesSharedByUser(Integer userId) {
        List<FileShare> shares = fileShareRepository.findBySharedByUserIdAndStatus(userId, FileShare.ShareStatus.ACTIVE);
        List<com.filemanagement.server.dto.FileDto> result = new java.util.ArrayList<>();
        for (FileShare share : shares) {
            fileRepository.findById(share.getFileId()).ifPresent(file -> {
                if (!Boolean.TRUE.equals(file.getIsDeleted())) {
                    result.add(toFileDto(file));
                }
            });
        }
        return result;
    }

    private com.filemanagement.server.dto.FileDto toFileDto(FileRecord file) {
        com.filemanagement.server.dto.FileDto dto = new com.filemanagement.server.dto.FileDto();
        dto.setId(file.getId());
        dto.setFilename(file.getFilename());
        dto.setFileType(file.getFileType());
        dto.setFileCategory(file.getFileCategory() != null ? file.getFileCategory().name() : "OTHER");
        dto.setFileSize(file.getFileSize());
        dto.setFolderId(file.getFolderId());
        dto.setOwnerId(file.getOwnerId());
        dto.setChecksum(file.getChecksum());
        dto.setExpiresAt(file.getExpiresAt());
        dto.setCreatedAt(file.getCreatedAt());
        dto.setUpdatedAt(file.getUpdatedAt());
        // Resolve owner name
        userRepository.findById(file.getOwnerId())
                .ifPresent(owner -> dto.setOwnerName(owner.getFullName()));
        return dto;
    }
}
