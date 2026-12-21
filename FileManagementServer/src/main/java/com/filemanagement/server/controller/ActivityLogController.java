package com.filemanagement.server.controller;

import com.filemanagement.server.dto.ActivityLogDto;
import com.filemanagement.server.dto.ApiResponse;
import com.filemanagement.server.entity.ActivityLog;
import com.filemanagement.server.entity.SystemSetting;
import com.filemanagement.server.entity.User;
import com.filemanagement.server.repository.ActivityLogRepository;
import com.filemanagement.server.repository.SystemSettingRepository;
import com.filemanagement.server.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * REST controller for activity log / audit trail and manager access policy.
 */
@RestController
@RequestMapping("/api/activity")
public class ActivityLogController {

    private static final String KEY_ALLOW_MANAGERS_ACTIVITY = "ALLOW_MANAGERS_ACTIVITY_LOGS";

    private final ActivityLogRepository activityLogRepository;
    private final UserRepository userRepository;
    private final SystemSettingRepository systemSettingRepository;

    public ActivityLogController(ActivityLogRepository activityLogRepository,
                                 UserRepository userRepository,
                                 SystemSettingRepository systemSettingRepository) {
        this.activityLogRepository = activityLogRepository;
        this.userRepository = userRepository;
        this.systemSettingRepository = systemSettingRepository;
    }

    /**
     * GET /api/activity
     * Get recent activity for the current user.
     */
    @GetMapping
    public ResponseEntity<?> getMyActivity(Authentication authentication) {
        User current = getUser(authentication);
        List<ActivityLogDto> logs = activityLogRepository
                .findTop50ByUserIdOrderByTimestampDesc(current.getId())
                .stream()
                .map(this::toDto)
                .collect(Collectors.toList());
        return ResponseEntity.ok(logs);
    }

    /**
     * GET /api/activity/all
     * Get all recent activity (Admin always; Manager only if Admin allowed Managers).
     */
    @GetMapping("/all")
    public ResponseEntity<?> getAllActivity(Authentication authentication) {
        User requester = getUser(authentication);
        boolean allowed = isAdminUser(requester)
                || (isManagerUser(requester) && isManagersActivityAllowed());
        if (!allowed) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(ApiResponse.error("Access denied: Activity catalog is restricted to Administrators"
                            + (isManagerUser(requester) ? " (not currently enabled for Managers)." : ".")));
        }
        List<ActivityLogDto> logs = activityLogRepository.findTop100ByOrderByTimestampDesc()
                .stream()
                .map(this::toDto)
                .collect(Collectors.toList());
        return ResponseEntity.ok(logs);
    }

    /**
     * GET /api/activity/manager-access
     * Check whether Administrators currently allow Managers to view the Activity Logs catalog.
     */
    @GetMapping("/manager-access")
    public ResponseEntity<?> getManagerActivityAccess() {
        boolean allowed = isManagersActivityAllowed();
        return ResponseEntity.ok(ApiResponse.ok("Manager activity access setting", Map.of("allowed", allowed)));
    }

    /**
     * PUT /api/activity/manager-access
     * Admin-only toggle allowing or revoking Manager access to the Activity Logs catalog.
     */
    @PutMapping("/manager-access")
    public ResponseEntity<?> setManagerActivityAccess(
            @RequestBody Map<String, Object> body,
            Authentication authentication) {
        User requester = getUser(authentication);
        if (!isAdminUser(requester)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(ApiResponse.error("Only Administrators can change Manager activity log permissions."));
        }

        Object rawAllowed = body != null ? body.get("allowed") : null;
        boolean allowed = rawAllowed instanceof Boolean
                ? (Boolean) rawAllowed
                : Boolean.parseBoolean(String.valueOf(rawAllowed));

        SystemSetting setting = systemSettingRepository.findById(KEY_ALLOW_MANAGERS_ACTIVITY)
                .orElse(new SystemSetting(KEY_ALLOW_MANAGERS_ACTIVITY, "false"));
        setting.setSettingValue(String.valueOf(allowed));
        setting.setUpdatedAt(LocalDateTime.now());
        systemSettingRepository.save(setting);

        ActivityLog audit = new ActivityLog();
        audit.setUserId(requester.getId());
        audit.setAction(ActivityLog.ActionType.PERMISSION_CHANGE);
        audit.setTargetType(ActivityLog.TargetType.ROLE);
        audit.setTargetName("MANAGER");
        audit.setDetails("Administrator " + (allowed ? "enabled" : "disabled") + " Manager access to Activity Logs");
        audit.setTimestamp(LocalDateTime.now());
        activityLogRepository.save(audit);

        return ResponseEntity.ok(ApiResponse.ok(
                allowed ? "Managers are now allowed to view Activity Logs."
                        : "Manager access to Activity Logs revoked.",
                Map.of("allowed", allowed)));
    }

    private boolean isManagersActivityAllowed() {
        return systemSettingRepository.findById(KEY_ALLOW_MANAGERS_ACTIVITY)
                .map(s -> Boolean.parseBoolean(s.getSettingValue()))
                .orElse(false);
    }

    private boolean isAdminUser(User user) {
        if (user == null || user.getRole() == null || user.getRole().getName() == null) {
            return false;
        }
        String role = user.getRole().getName();
        return "ADMINISTRATOR".equalsIgnoreCase(role) || "ADMIN".equalsIgnoreCase(role);
    }

    private boolean isManagerUser(User user) {
        if (user == null || user.getRole() == null || user.getRole().getName() == null) {
            return false;
        }
        return "MANAGER".equalsIgnoreCase(user.getRole().getName());
    }

    private ActivityLogDto toDto(ActivityLog log) {
        ActivityLogDto dto = new ActivityLogDto();
        dto.setId(log.getId());
        dto.setUserId(log.getUserId());
        dto.setAction(log.getAction() != null ? log.getAction().name() : null);
        dto.setTargetType(log.getTargetType() != null ? log.getTargetType().name() : null);
        dto.setTargetId(log.getTargetId());
        dto.setTargetName(log.getTargetName());
        dto.setDetails(log.getDetails());
        dto.setIpAddress(log.getIpAddress());
        dto.setTimestamp(log.getTimestamp());
        if (log.getUserId() != null) {
            userRepository.findById(log.getUserId())
                    .ifPresent(u -> dto.setUsername(u.getUsername()));
        }
        return dto;
    }

    private User getUser(Authentication authentication) {
        String username = authentication.getName();
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found: " + username));
    }
}
