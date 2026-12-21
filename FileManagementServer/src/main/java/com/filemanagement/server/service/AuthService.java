package com.filemanagement.server.service;

import com.filemanagement.server.dto.*;
import com.filemanagement.server.entity.ActivityLog;
import com.filemanagement.server.entity.Notification;
import com.filemanagement.server.entity.User;
import com.filemanagement.server.repository.ActivityLogRepository;
import com.filemanagement.server.repository.NotificationRepository;
import com.filemanagement.server.repository.UserRepository;
import com.filemanagement.server.security.JwtTokenProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

/**
 * Authentication service handling login, registration, and JWT token management.
 */
@Service
public class AuthService {

    private static final Set<String> ALLOWED_ID_EXTENSIONS =
            Set.of("png", "jpg", "jpeg", "gif", "bmp", "webp");

    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ActivityLogRepository activityLogRepository;
    private final NotificationRepository notificationRepository;

    @Value("${file.storage.base-path:${FILE_STORAGE_PATH:./storage}}")
    private String storagePath;

    public AuthService(AuthenticationManager authenticationManager,
                       JwtTokenProvider jwtTokenProvider,
                       UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       ActivityLogRepository activityLogRepository,
                       NotificationRepository notificationRepository) {
        this.authenticationManager = authenticationManager;
        this.jwtTokenProvider = jwtTokenProvider;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.activityLogRepository = activityLogRepository;
        this.notificationRepository = notificationRepository;
    }

    /**
     * Authenticate user and return JWT token.
     */
    @Transactional
    public AuthResponse login(LoginRequest request) {
        String identifier = request.getUsername().trim();

        // Authenticate with Spring Security (accepts username or email)
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            identifier,
                            request.getPassword()
                    )
            );
        } catch (DisabledException ex) {
            User blocked = userRepository.findByUsername(identifier)
                    .or(() -> userRepository.findByEmail(identifier))
                    .orElse(null);
            if (blocked != null && blocked.getStatus() == User.UserStatus.PENDING) {
                throw new RuntimeException(
                        "Your account is pending Administrator verification of your identification.");
            }
            if (blocked != null && blocked.getStatus() == User.UserStatus.DELETED) {
                throw new RuntimeException("This account has been deactivated. Contact an administrator.");
            }
            throw new RuntimeException("Your account is "
                    + (blocked != null ? blocked.getStatus() : "disabled")
                    + ". Contact an administrator.");
        }

        // Generate JWT token (principal is always canonical username)
        String token = jwtTokenProvider.generateToken(authentication);

        // Update last login timestamp
        User user = userRepository.findByUsername(identifier)
                .or(() -> userRepository.findByEmail(identifier))
                .orElseThrow(() -> new RuntimeException("User not found"));
        userRepository.updateLastLogin(user.getId());

        // Log activity
        ActivityLog log = new ActivityLog();
        log.setUserId(user.getId());
        log.setAction(ActivityLog.ActionType.LOGIN);
        log.setTargetType(ActivityLog.TargetType.SYSTEM);
        log.setTargetId(user.getId());
        log.setTargetName(user.getUsername());
        log.setDetails("User logged in via REST API");
        activityLogRepository.save(log);

        // Build response
        UserProfileDto profile = mapToProfile(user);
        return new AuthResponse(token, profile);
    }

    /**
     * Register a new user (JSON registration; creates account in PENDING state until admin verifies ID).
     */
    @Transactional
    public UserProfileDto register(RegisterRequest request) {
        return register(request, null);
    }

    /**
     * Register a new user with required identification number and optional ID document image.
     * Account starts as PENDING until an administrator verifies the submitted identification.
     */
    @Transactional
    public UserProfileDto register(RegisterRequest request, MultipartFile idDocument) {
        String username = request.getUsername() != null ? request.getUsername().trim() : "";
        String email = request.getEmail() != null ? request.getEmail().trim() : "";
        String fullName = request.getFullName() != null ? request.getFullName().trim() : "";
        String idNumber = request.getIdentificationNumber() != null ? request.getIdentificationNumber().trim() : "";

        if (idNumber.length() < 3) {
            throw new RuntimeException("Valid identification number (at least 3 characters) is required");
        }

        // Check uniqueness
        if (userRepository.existsByUsername(username)) {
            throw new RuntimeException("Username is already taken");
        }
        if (userRepository.existsByEmail(email)) {
            throw new RuntimeException("Email is already in use");
        }
        if (userRepository.existsByIdentificationNumberAndStatusNot(idNumber, User.UserStatus.DELETED)) {
            throw new RuntimeException("This identification number is already registered");
        }

        String idDocUrl = saveIdentificationDocument(username, idDocument);

        // Create user in PENDING state awaiting Admin verification
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setFullName(fullName);
        user.setIdentificationNumber(idNumber);
        user.setIdentificationDocUrl(idDocUrl);
        user.setRoleId(3); // Default USER role (matching existing schema)
        user.setStatus(User.UserStatus.PENDING);
        user.setStorageQuota(1073741824L); // 1 GB
        user.setUsedStorage(0L);

        User saved = userRepository.save(user);

        // Log activity
        ActivityLog log = new ActivityLog();
        log.setUserId(saved.getId());
        log.setAction(ActivityLog.ActionType.USER_MANAGEMENT);
        log.setTargetType(ActivityLog.TargetType.USER);
        log.setTargetId(saved.getId());
        log.setTargetName(saved.getUsername());
        log.setDetails("Self-registered with ID '" + idNumber + "' (pending admin verification)");
        activityLogRepository.save(log);

        // Notify all active Administrators
        for (User admin : userRepository.findByRoleId(1)) {
            if (admin.getStatus() == User.UserStatus.ACTIVE) {
                notificationRepository.save(new Notification(
                        admin.getId(),
                        "🪪 New User ID Verification Pending",
                        saved.getFullName() + " (@" + saved.getUsername() + ") registered with ID '"
                                + idNumber + "' and is waiting for verification.",
                        Notification.NotificationType.SECURITY
                ));
            }
        }

        return mapToProfile(saved);
    }

    private String saveIdentificationDocument(String username, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        String original = file.getOriginalFilename();
        String ext = (original != null && original.contains("."))
                ? original.substring(original.lastIndexOf('.') + 1).toLowerCase()
                : "jpg";
        String contentType = file.getContentType();
        boolean validType = (contentType != null && contentType.startsWith("image/"))
                || ALLOWED_ID_EXTENSIONS.contains(ext);
        if (!validType) {
            throw new RuntimeException("Identification document must be an image (PNG, JPG, GIF, WEBP)");
        }
        if (file.getSize() > 5 * 1024 * 1024) {
            throw new RuntimeException("Identification image must be under 5 MB");
        }
        try {
            Path idDir = Paths.get(storagePath, "id_docs").toAbsolutePath().normalize();
            Files.createDirectories(idDir);
            String safeUser = username.replaceAll("[^a-zA-Z0-9_-]", "_");
            String fileName = "id_" + safeUser + "_" + UUID.randomUUID().toString().substring(0, 8) + "." + ext;
            Path dest = idDir.resolve(fileName).normalize();
            Files.copy(file.getInputStream(), dest, StandardCopyOption.REPLACE_EXISTING);
            return "/api/users/id-doc/" + fileName;
        } catch (Exception e) {
            throw new RuntimeException("Failed to save identification image: " + e.getMessage(), e);
        }
    }

    /**
     * Map User entity to UserProfileDto (excludes password hash).
     */
    public UserProfileDto mapToProfile(User user) {
        UserProfileDto dto = new UserProfileDto();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setEmail(user.getEmail());
        dto.setFullName(user.getFullName());
        dto.setRoleId(user.getRoleId());
        dto.setRoleName(user.getRole() != null ? user.getRole().getName() : "USER");
        dto.setStatus(user.getStatus().name());
        dto.setStorageQuota(user.getStorageQuota());
        dto.setUsedStorage(user.getUsedStorage());
        dto.setCreatedAt(user.getCreatedAt());
        dto.setLastLogin(user.getLastLogin());
        dto.setDeletedAt(user.getDeletedAt());
        dto.setAvatarUrl(user.getAvatarUrl());
        dto.setIdentificationNumber(user.getIdentificationNumber());
        dto.setIdentificationDocUrl(user.getIdentificationDocUrl());
        return dto;
    }
}
