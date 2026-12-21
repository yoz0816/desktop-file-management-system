package com.filemanagement.server.controller;

import com.filemanagement.server.dto.ApiResponse;
import com.filemanagement.server.dto.UserProfileDto;
import com.filemanagement.server.entity.ActivityLog;
import com.filemanagement.server.entity.Notification;
import com.filemanagement.server.entity.User;
import com.filemanagement.server.repository.ActivityLogRepository;
import com.filemanagement.server.repository.FileRepository;
import com.filemanagement.server.repository.FolderRepository;
import com.filemanagement.server.repository.NotificationRepository;
import com.filemanagement.server.repository.UserRepository;
import com.filemanagement.server.service.AuthService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * REST controller for user profile and management operations.
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private static final Set<String> ALLOWED_IMAGE_EXTENSIONS =
            Set.of("png", "jpg", "jpeg", "gif", "bmp", "webp");

    private final UserRepository userRepository;
    private final AuthService authService;
    private final PasswordEncoder passwordEncoder;
    private final FileRepository fileRepository;
    private final FolderRepository folderRepository;
    private final ActivityLogRepository activityLogRepository;
    private final NotificationRepository notificationRepository;

    @Value("${file.storage.base-path:${FILE_STORAGE_PATH:./storage}}")
    private String storagePath;

    public UserController(UserRepository userRepository,
                          AuthService authService,
                          PasswordEncoder passwordEncoder,
                          FileRepository fileRepository,
                          FolderRepository folderRepository,
                          ActivityLogRepository activityLogRepository,
                          NotificationRepository notificationRepository) {
        this.userRepository = userRepository;
        this.authService = authService;
        this.passwordEncoder = passwordEncoder;
        this.fileRepository = fileRepository;
        this.folderRepository = folderRepository;
        this.activityLogRepository = activityLogRepository;
        this.notificationRepository = notificationRepository;
    }

    /**
     * GET /api/users/me
     * Get current user profile.
     */
    @GetMapping("/me")
    public ResponseEntity<?> getMyProfile(Authentication authentication) {
        User user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        return ResponseEntity.ok(authService.mapToProfile(user));
    }

    /**
     * PUT /api/users/me
     * Update current user profile (full name, email).
     */
    @PutMapping("/me")
    public ResponseEntity<?> updateMyProfile(
            @RequestBody Map<String, String> body,
            Authentication authentication) {
        try {
            User user = userRepository.findByUsername(authentication.getName())
                    .orElseThrow(() -> new RuntimeException("User not found"));

            if (body.containsKey("fullName")) {
                user.setFullName(body.get("fullName"));
            }
            if (body.containsKey("email")) {
                String newEmail = body.get("email");
                if (!newEmail.equals(user.getEmail()) && userRepository.existsByEmail(newEmail)) {
                    throw new RuntimeException("Email already in use");
                }
                user.setEmail(newEmail);
            }

            User saved = userRepository.save(user);
            return ResponseEntity.ok(ApiResponse.ok("Profile updated", authService.mapToProfile(saved)));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * PUT /api/users/me/password
     * Change current user's password.
     */
    @PutMapping("/me/password")
    public ResponseEntity<?> changePassword(
            @RequestBody Map<String, String> body,
            Authentication authentication) {
        try {
            User user = userRepository.findByUsername(authentication.getName())
                    .orElseThrow(() -> new RuntimeException("User not found"));

            String currentPassword = body.get("currentPassword");
            String newPassword = body.get("newPassword");

            if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
                throw new RuntimeException("Current password is incorrect");
            }

            if (newPassword == null || newPassword.length() < 6) {
                throw new RuntimeException("New password must be at least 6 characters");
            }

            user.setPasswordHash(passwordEncoder.encode(newPassword));
            userRepository.save(user);

            return ResponseEntity.ok(ApiResponse.ok("Password changed successfully"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * GET /api/users/search?q=query
     * Search non-deleted users (for sharing / adding permissions).
     */
    @GetMapping("/search")
    public ResponseEntity<?> searchUsers(@RequestParam("q") String query) {
        List<UserProfileDto> users = userRepository.searchActiveUsers(query, User.UserStatus.DELETED).stream()
                .map(authService::mapToProfile)
                .collect(Collectors.toList());
        return ResponseEntity.ok(users);
    }

    /**
     * GET /api/users
     * List user profiles (excludes soft-deleted users unless includeDeleted=true).
     */
    @GetMapping
    public ResponseEntity<?> listAllUsers(
            @RequestParam(value = "includeDeleted", defaultValue = "false") boolean includeDeleted) {
        List<User> source = includeDeleted
                ? userRepository.findAll()
                : userRepository.findByStatusNot(User.UserStatus.DELETED);
        List<UserProfileDto> users = source.stream()
                .map(authService::mapToProfile)
                .collect(Collectors.toList());
        return ResponseEntity.ok(users);
    }

    /**
     * GET /api/users/deleted
     * List soft-deleted user profiles so an admin can review and restore them.
     */
    @GetMapping("/deleted")
    public ResponseEntity<?> listDeletedUsers(Authentication authentication) {
        User requester = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        if (!isAdminUser(requester)) {
            return ResponseEntity.status(403).body(ApiResponse.error("Admin only"));
        }
        List<UserProfileDto> users = userRepository.findByStatus(User.UserStatus.DELETED).stream()
                .map(authService::mapToProfile)
                .collect(Collectors.toList());
        return ResponseEntity.ok(users);
    }

    /**
     * GET /api/users/{id}/profile
     * Admin (or self) views full profile and storage file/folder counts for a specific user.
     */
    @GetMapping("/{id}/profile")
    public ResponseEntity<?> getUserProfileById(@PathVariable Integer id, Authentication authentication) {
        User requester = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        if (!isAdminUser(requester) && !requester.getId().equals(id)) {
            return ResponseEntity.status(403).body(ApiResponse.error("Admin access required"));
        }
        User target = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Target user not found"));
        UserProfileDto dto = authService.mapToProfile(target);
        Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("profile", dto);
        result.put("fileCount", fileRepository.countByOwner(id));
        result.put("folderCount", folderRepository.countByOwner(id));
        return ResponseEntity.ok(ApiResponse.ok("Profile loaded", result));
    }

    /**
     * PUT /api/users/{id}
     * Admin updates a user's profile fields (fullName, email, storageQuota).
     */
    @PutMapping("/{id}")
    public ResponseEntity<?> updateUserByAdmin(
            @PathVariable Integer id,
            @RequestBody Map<String, Object> body,
            Authentication authentication) {
        User requester = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        if (!isAdminUser(requester)) {
            return ResponseEntity.status(403).body(ApiResponse.error("Admin only"));
        }
        try {
            User target = userRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("User not found"));
            if (body.get("fullName") instanceof String fn && !fn.isBlank()) {
                target.setFullName(fn.trim());
            }
            if (body.get("email") instanceof String em && !em.isBlank()) {
                String trimmed = em.trim();
                if (!trimmed.equalsIgnoreCase(target.getEmail()) && userRepository.existsByEmail(trimmed)) {
                    throw new RuntimeException("Email already in use");
                }
                target.setEmail(trimmed);
            }
            if (body.get("storageQuota") instanceof Number q && q.longValue() > 0) {
                target.setStorageQuota(q.longValue());
            }
            User saved = userRepository.save(target);
            return ResponseEntity.ok(ApiResponse.ok("User profile updated", authService.mapToProfile(saved)));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    // ================================================================
    // AVATAR / PROFILE PHOTO UPLOAD
    // ================================================================

    /**
     * POST /api/users/me/avatar
     * Upload or update profile photo for the currently logged-in user.
     */
    @PostMapping("/me/avatar")
    public ResponseEntity<?> uploadMyAvatar(
            @RequestParam("file") MultipartFile file,
            Authentication authentication) {
        return handleAvatarUpload(file, authentication.getName());
    }

    /**
     * POST /api/users/{id}/avatar
     * Admin can upload/update avatar for any user.
     */
    @PostMapping("/{id}/avatar")
    public ResponseEntity<?> uploadAvatarForUser(
            @PathVariable Integer id,
            @RequestParam("file") MultipartFile file,
            Authentication authentication) {
        // Verify requester is admin or is the same user
        User requester = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        User target = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Target user not found"));

        boolean isAdmin = isAdminUser(requester);
        boolean isSelf  = requester.getId().equals(target.getId());

        if (!isAdmin && !isSelf) {
            return ResponseEntity.status(403)
                    .body(ApiResponse.error("Permission denied: only admin can update another user's avatar"));
        }
        return handleAvatarUpload(file, target.getUsername());
    }

    /**
     * DELETE /api/users/me/avatar
     * Remove profile photo for the currently logged-in user.
     */
    @DeleteMapping("/me/avatar")
    public ResponseEntity<?> removeMyAvatar(Authentication authentication) {
        User user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        user.setAvatarUrl(null);
        userRepository.save(user);
        return ResponseEntity.ok(ApiResponse.ok("Avatar removed", authService.mapToProfile(user)));
    }

    /**
     * PUT /api/users/{id}/role
     * Admin changes a user's role.
     */
    @PutMapping("/{id}/role")
    public ResponseEntity<?> changeUserRole(
            @PathVariable Integer id,
            @RequestBody Map<String, Integer> body,
            Authentication authentication) {
        User requester = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        if (!isAdminUser(requester)) {
            return ResponseEntity.status(403).body(ApiResponse.error("Admin only"));
        }
        try {
            User target = userRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("User not found"));
            Integer newRoleId = body.get("roleId");
            if (newRoleId == null) throw new RuntimeException("roleId is required");
            target.setRoleId(newRoleId);
            userRepository.save(target);
            return ResponseEntity.ok(ApiResponse.ok("Role updated", authService.mapToProfile(target)));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * PUT /api/users/{id}/status
     * Admin activates, suspends, or deactivates a user account.
     */
    @PutMapping("/{id}/status")
    public ResponseEntity<?> changeUserStatus(
            @PathVariable Integer id,
            @RequestBody Map<String, String> body,
            Authentication authentication) {
        User requester = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        if (!isAdminUser(requester)) {
            return ResponseEntity.status(403).body(ApiResponse.error("Admin only"));
        }
        try {
            User target = userRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("User not found"));
            String statusStr = body.get("status");
            User.UserStatus newStatus = User.UserStatus.valueOf(statusStr.toUpperCase());
            target.setStatus(newStatus);
            target.setDeletedAt(newStatus == User.UserStatus.DELETED ? LocalDateTime.now() : null);
            userRepository.save(target);
            return ResponseEntity.ok(ApiResponse.ok("Status updated to " + newStatus,
                    authService.mapToProfile(target)));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * GET /api/users/avatar/{filename}
     * Serve an avatar image file (accessible to all authenticated users).
     */
    @GetMapping("/avatar/{filename}")
    public ResponseEntity<?> getAvatar(@PathVariable String filename) {
        return serveStoredImage("avatars", filename);
    }

    /**
     * GET /api/users/id-doc/{filename}
     * Serve a user's uploaded identification document image (Admin only).
     */
    @GetMapping("/id-doc/{filename}")
    public ResponseEntity<?> getIdentificationDocument(
            @PathVariable String filename,
            Authentication authentication) {
        User requester = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        if (!isAdminUser(requester)) {
            return ResponseEntity.status(403).body(ApiResponse.error("Admin only"));
        }
        return serveStoredImage("id_docs", filename);
    }

    private ResponseEntity<?> serveStoredImage(String subDir, String filename) {
        try {
            String safeName = Paths.get(filename).getFileName().toString();
            Path dir = Paths.get(storagePath, subDir).toAbsolutePath().normalize();
            Path filePath = dir.resolve(safeName).normalize();
            if (!filePath.startsWith(dir) || !Files.exists(filePath)) {
                return ResponseEntity.notFound().build();
            }
            byte[] data = Files.readAllBytes(filePath);
            String contentType = Files.probeContentType(filePath);
            if (contentType == null) contentType = "image/jpeg";
            return ResponseEntity.ok()
                    .header("Content-Type", contentType)
                    .header("Cache-Control", "max-age=86400")
                    .body(data);
        } catch (IOException e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * PUT /api/users/{id}/password
     * Admin resets another user's password (plain-text new password, hashed server-side).
     */
    @PutMapping("/{id}/password")
    public ResponseEntity<?> resetUserPasswordByAdmin(
            @PathVariable Integer id,
            @RequestBody Map<String, String> body,
            Authentication authentication) {
        User requester = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        if (!isAdminUser(requester)) {
            return ResponseEntity.status(403).body(ApiResponse.error("Admin only"));
        }
        try {
            User target = userRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("User #" + id + " not found"));
            String newPassword = body.get("newPassword");
            if (newPassword == null || newPassword.length() < 6) {
                throw new RuntimeException("Password must be at least 6 characters");
            }
            target.setPasswordHash(passwordEncoder.encode(newPassword));
            userRepository.save(target);
            return ResponseEntity.ok(ApiResponse.ok("Password reset for '" + target.getUsername() + "'", null));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    // ================================================================
    // PRIVATE HELPERS
    // ================================================================

    /**
     * DELETE /api/users/{id}?permanent=false
     * Admin deletes a user account:
     * - By default (permanent=false), performs a soft-delete (status=DELETED, deletedAt=now)
     *   so the account and all files remain recoverable via PUT /api/users/{id}/restore.
     * - When permanent=true, removes the user record and avatar permanently.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteUserById(
            @PathVariable Integer id,
            @RequestParam(value = "permanent", defaultValue = "false") boolean permanent,
            Authentication authentication) {
        User requester = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        if (!isAdminUser(requester)) {
            return ResponseEntity.status(403).body(ApiResponse.error("Admin only"));
        }
        if (requester.getId().equals(id)) {
            return ResponseEntity.badRequest().body(ApiResponse.error("You cannot delete your own account"));
        }
        try {
            User target = userRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("User #" + id + " not found"));
            if (permanent) {
                if (target.getAvatarUrl() != null) {
                    try {
                        String fname = target.getAvatarUrl().replaceFirst("/api/users/avatar/", "");
                        Path avatarDir = Paths.get(storagePath, "avatars").toAbsolutePath().normalize();
                        Files.deleteIfExists(avatarDir.resolve(fname).normalize());
                    } catch (Exception ignored) {}
                }
                userRepository.delete(target);
                activityLogRepository.save(new ActivityLog(
                        requester.getId(), ActivityLog.ActionType.DELETE, ActivityLog.TargetType.USER,
                        target.getId(), target.getUsername(), "Permanently deleted user account"));
                return ResponseEntity.ok(ApiResponse.ok("User '" + target.getUsername() + "' permanently deleted", null));
            }

            if (target.getStatus() == User.UserStatus.DELETED) {
                return ResponseEntity.badRequest().body(ApiResponse.error("User is already in Deleted Users"));
            }
            target.setStatus(User.UserStatus.DELETED);
            target.setDeletedAt(LocalDateTime.now());
            userRepository.save(target);
            activityLogRepository.save(new ActivityLog(
                    requester.getId(), ActivityLog.ActionType.DELETE, ActivityLog.TargetType.USER,
                    target.getId(), target.getUsername(), "Moved user account to Deleted Users (recoverable)"));
            return ResponseEntity.ok(ApiResponse.ok(
                    "User '" + target.getUsername() + "' moved to Deleted Users", authService.mapToProfile(target)));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * PUT /api/users/{id}/approve
     * Admin verifies a pending user's identification and activates their account.
     */
    @PutMapping("/{id}/approve")
    public ResponseEntity<?> approvePendingUser(
            @PathVariable Integer id,
            Authentication authentication) {
        User requester = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        if (!isAdminUser(requester)) {
            return ResponseEntity.status(403).body(ApiResponse.error("Admin only"));
        }
        try {
            User target = userRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("User #" + id + " not found"));
            if (target.getStatus() == User.UserStatus.DELETED) {
                return ResponseEntity.badRequest().body(ApiResponse.error("Restore deleted user before approving"));
            }
            target.setStatus(User.UserStatus.ACTIVE);
            target.setDeletedAt(null);
            User saved = userRepository.save(target);
            activityLogRepository.save(new ActivityLog(
                    requester.getId(), ActivityLog.ActionType.USER_MANAGEMENT, ActivityLog.TargetType.USER,
                    target.getId(), target.getUsername(),
                    "Admin verified ID '" + (target.getIdentificationNumber() != null ? target.getIdentificationNumber() : "")
                            + "' and approved user account"));
            notificationRepository.save(new Notification(
                    target.getId(),
                    "✅ Account Approved",
                    "Your identification has been verified by an Administrator. You can now sign in.",
                    Notification.NotificationType.SECURITY
            ));
            return ResponseEntity.ok(ApiResponse.ok(
                    "User '" + target.getUsername() + "' verified and approved", authService.mapToProfile(saved)));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * PUT /api/users/{id}/reject
     * Admin rejects a pending registration (moves account to Deleted Users).
     */
    @PutMapping("/{id}/reject")
    public ResponseEntity<?> rejectPendingUser(
            @PathVariable Integer id,
            Authentication authentication) {
        User requester = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        if (!isAdminUser(requester)) {
            return ResponseEntity.status(403).body(ApiResponse.error("Admin only"));
        }
        try {
            User target = userRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("User #" + id + " not found"));
            target.setStatus(User.UserStatus.DELETED);
            target.setDeletedAt(LocalDateTime.now());
            User saved = userRepository.save(target);
            activityLogRepository.save(new ActivityLog(
                    requester.getId(), ActivityLog.ActionType.DELETE, ActivityLog.TargetType.USER,
                    target.getId(), target.getUsername(), "Admin rejected pending identification registration"));
            return ResponseEntity.ok(ApiResponse.ok(
                    "Registration for '" + target.getUsername() + "' rejected", authService.mapToProfile(saved)));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * PUT /api/users/{id}/restore
     * Admin restores a previously soft-deleted user back to ACTIVE status.
     */
    @PutMapping("/{id}/restore")
    public ResponseEntity<?> restoreDeletedUser(
            @PathVariable Integer id,
            Authentication authentication) {
        User requester = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        if (!isAdminUser(requester)) {
            return ResponseEntity.status(403).body(ApiResponse.error("Admin only"));
        }
        try {
            User target = userRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("User #" + id + " not found"));
            if (target.getStatus() != User.UserStatus.DELETED) {
                return ResponseEntity.badRequest().body(ApiResponse.error("User is not deleted"));
            }
            target.setStatus(User.UserStatus.ACTIVE);
            target.setDeletedAt(null);
            User saved = userRepository.save(target);
            activityLogRepository.save(new ActivityLog(
                    requester.getId(), ActivityLog.ActionType.RESTORE, ActivityLog.TargetType.USER,
                    target.getId(), target.getUsername(), "Admin restored deleted user account"));
            return ResponseEntity.ok(ApiResponse.ok(
                    "User '" + target.getUsername() + "' restored successfully", authService.mapToProfile(saved)));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    private boolean isAdminUser(User user) {
        if (user == null || user.getRole() == null || user.getRole().getName() == null) {
            return false;
        }
        String roleName = user.getRole().getName();
        return "ADMINISTRATOR".equalsIgnoreCase(roleName) || "ADMIN".equalsIgnoreCase(roleName);
    }

    private ResponseEntity<?> handleAvatarUpload(MultipartFile file, String username) {
        try {
            if (file.isEmpty()) {
                return ResponseEntity.badRequest().body(ApiResponse.error("No file provided"));
            }
            String ext = getExtension(file.getOriginalFilename());
            String contentType = file.getContentType();
            boolean validContentType = contentType != null && contentType.startsWith("image/");
            boolean validExt = ALLOWED_IMAGE_EXTENSIONS.contains(ext);
            if (!validContentType && !validExt) {
                return ResponseEntity.badRequest().body(ApiResponse.error("Only image files (PNG, JPG, GIF, WEBP) are allowed"));
            }
            if (file.getSize() > 5 * 1024 * 1024) { // 5 MB limit
                return ResponseEntity.badRequest().body(ApiResponse.error("Image must be under 5 MB"));
            }

            // Save avatar to storage/avatars/
            Path avatarDir = Paths.get(storagePath, "avatars").toAbsolutePath().normalize();
            Files.createDirectories(avatarDir);

            String fileName = "avatar_" + username + "_" + UUID.randomUUID().toString().substring(0, 8) + "." + ext;
            Path dest = avatarDir.resolve(fileName).normalize();
            Files.copy(file.getInputStream(), dest, StandardCopyOption.REPLACE_EXISTING);

            // Build URL path accessible via /api/users/avatar/{filename}
            String avatarUrl = "/api/users/avatar/" + fileName;

            User user = userRepository.findByUsername(username)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            // Delete old avatar file if it exists
            if (user.getAvatarUrl() != null) {
                try {
                    String oldFile = user.getAvatarUrl().replaceFirst("/api/users/avatar/", "");
                    Path oldPath = avatarDir.resolve(oldFile);
                    Files.deleteIfExists(oldPath);
                } catch (Exception ignored) {}
            }

            user.setAvatarUrl(avatarUrl);
            userRepository.save(user);

            return ResponseEntity.ok(ApiResponse.ok("Avatar uploaded successfully",
                    authService.mapToProfile(user)));
        } catch (IOException e) {
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("Failed to save avatar: " + e.getMessage()));
        }
    }

    private String getExtension(String filename) {
        if (filename == null || !filename.contains(".")) return "jpg";
        return filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
    }
}
