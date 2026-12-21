package com.filemanagement.server.controller;

import com.filemanagement.server.dto.ApiResponse;
import com.filemanagement.server.dto.FileCommentDto;
import com.filemanagement.server.entity.*;
import com.filemanagement.server.repository.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * REST controller for file comments & collaborator annotations.
 */
@RestController
@RequestMapping("/api/files/{fileId}/comments")
public class FileCommentController {

    private final FileCommentRepository commentRepository;
    private final FileRepository fileRepository;
    private final FileShareRepository fileShareRepository;
    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;

    public FileCommentController(FileCommentRepository commentRepository,
                                 FileRepository fileRepository,
                                 FileShareRepository fileShareRepository,
                                 UserRepository userRepository,
                                 NotificationRepository notificationRepository) {
        this.commentRepository = commentRepository;
        this.fileRepository = fileRepository;
        this.fileShareRepository = fileShareRepository;
        this.userRepository = userRepository;
        this.notificationRepository = notificationRepository;
    }

    @GetMapping
    public ResponseEntity<?> listComments(@PathVariable Integer fileId, Authentication authentication) {
        try {
            User user = getCurrentUser(authentication);
            FileRecord file = fileRepository.findById(fileId)
                    .orElseThrow(() -> new RuntimeException("File not found"));
            ensureAccess(file, user);

            List<FileCommentDto> dtos = commentRepository.findByFileIdOrderByCreatedAtAsc(fileId)
                    .stream().map(this::toDto).collect(Collectors.toList());
            return ResponseEntity.ok(dtos);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @PostMapping
    @Transactional
    public ResponseEntity<?> addComment(@PathVariable Integer fileId,
                                        @RequestBody Map<String, String> body,
                                        Authentication authentication) {
        try {
            User user = getCurrentUser(authentication);
            FileRecord file = fileRepository.findById(fileId)
                    .orElseThrow(() -> new RuntimeException("File not found"));
            ensureAccess(file, user);

            String text = body != null ? body.get("commentText") : null;
            if (text == null || text.isBlank()) {
                return ResponseEntity.badRequest().body(ApiResponse.error("Comment cannot be empty"));
            }

            FileComment comment = new FileComment();
            comment.setFileId(fileId);
            comment.setUserId(user.getId());
            comment.setCommentText(text.trim());
            FileComment saved = commentRepository.save(comment);

            // Notify file owner if someone else commented
            if (!file.getOwnerId().equals(user.getId())) {
                Notification notif = new Notification(
                        file.getOwnerId(),
                        "💬 New File Comment",
                        user.getFullName() + " commented on '" + file.getFilename() + "': " + truncate(text.trim(), 80),
                        Notification.NotificationType.SHARE
                );
                notificationRepository.save(notif);
            }

            FileCommentDto dto = toDto(saved);
            dto.setAuthorName(user.getFullName());
            dto.setAuthorUsername(user.getUsername());
            return ResponseEntity.ok(ApiResponse.ok("Comment posted", dto));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    @DeleteMapping("/{commentId}")
    @Transactional
    public ResponseEntity<?> deleteComment(@PathVariable Integer fileId,
                                           @PathVariable Integer commentId,
                                           Authentication authentication) {
        try {
            User user = getCurrentUser(authentication);
            FileRecord file = fileRepository.findById(fileId)
                    .orElseThrow(() -> new RuntimeException("File not found"));
            FileComment comment = commentRepository.findById(commentId)
                    .orElseThrow(() -> new RuntimeException("Comment not found"));

            if (!comment.getFileId().equals(fileId)) {
                return ResponseEntity.badRequest().body(ApiResponse.error("Comment does not belong to this file"));
            }

            boolean isAdmin = user.getRole() != null && "ADMINISTRATOR".equalsIgnoreCase(user.getRole().getName());
            boolean isAuthor = comment.getUserId().equals(user.getId());
            boolean isFileOwner = file.getOwnerId().equals(user.getId());
            if (!isAdmin && !isAuthor && !isFileOwner) {
                return ResponseEntity.status(403).body(ApiResponse.error("Not authorized to delete this comment"));
            }

            commentRepository.delete(comment);
            return ResponseEntity.ok(ApiResponse.ok("Comment deleted"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    private void ensureAccess(FileRecord file, User user) {
        boolean isAdmin = user.getRole() != null && "ADMINISTRATOR".equalsIgnoreCase(user.getRole().getName());
        boolean isOwner = file.getOwnerId().equals(user.getId());
        boolean isShared = fileShareRepository.existsByFileIdAndSharedWithUserIdAndStatus(
                file.getId(), user.getId(), FileShare.ShareStatus.ACTIVE);
        if (!isAdmin && !isOwner && !isShared) {
            throw new RuntimeException("Access denied");
        }
    }

    private User getCurrentUser(Authentication authentication) {
        return userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    private FileCommentDto toDto(FileComment c) {
        FileCommentDto dto = new FileCommentDto();
        dto.setId(c.getId());
        dto.setFileId(c.getFileId());
        dto.setUserId(c.getUserId());
        dto.setCommentText(c.getCommentText());
        dto.setCreatedAt(c.getCreatedAt());
        if (c.getAuthor() != null) {
            dto.setAuthorName(c.getAuthor().getFullName());
            dto.setAuthorUsername(c.getAuthor().getUsername());
        } else {
            userRepository.findById(c.getUserId()).ifPresent(u -> {
                dto.setAuthorName(u.getFullName());
                dto.setAuthorUsername(u.getUsername());
            });
        }
        return dto;
    }

    private String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 3) + "...";
    }
}
