package com.filemanagement.server.controller;

import com.filemanagement.server.dto.ApiResponse;
import com.filemanagement.server.dto.ShareRequest;
import com.filemanagement.server.entity.User;
import com.filemanagement.server.repository.UserRepository;
import com.filemanagement.server.service.SharingService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST controller for file sharing operations.
 */
@RestController
@RequestMapping("/api/sharing")
public class SharingController {

    private final SharingService sharingService;
    private final UserRepository userRepository;

    public SharingController(SharingService sharingService, UserRepository userRepository) {
        this.sharingService = sharingService;
        this.userRepository = userRepository;
    }

    /**
     * POST /api/sharing
     * Share a file with another user.
     */
    @PostMapping
    public ResponseEntity<?> shareFile(
            @Valid @RequestBody ShareRequest request,
            Authentication authentication) {
        try {
            Integer userId = getUserId(authentication);
            Map<String, Object> result = sharingService.shareFile(request, userId);
            return ResponseEntity.ok(ApiResponse.ok("File shared successfully", result));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * DELETE /api/sharing/{shareId}
     * Revoke a file share.
     */
    @DeleteMapping("/{shareId}")
    public ResponseEntity<?> revokeShare(
            @PathVariable Integer shareId,
            Authentication authentication) {
        try {
            Integer userId = getUserId(authentication);
            sharingService.revokeShare(shareId, userId);
            return ResponseEntity.ok(ApiResponse.ok("Share revoked"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * GET /api/sharing/shared-with-me
     * Get files shared with the current user.
     */
    @GetMapping("/shared-with-me")
    public ResponseEntity<?> getSharedWithMe(Authentication authentication) {
        try {
            Integer userId = getUserId(authentication);
            return ResponseEntity.ok(ApiResponse.ok("Files shared with you", sharingService.getFilesSharedWithUser(userId)));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * GET /api/sharing/shared-by-me
     * Get files shared by the current user.
     */
    @GetMapping("/shared-by-me")
    public ResponseEntity<?> getSharedByMe(Authentication authentication) {
        try {
            Integer userId = getUserId(authentication);
            return ResponseEntity.ok(ApiResponse.ok("Files shared by you", sharingService.getFilesSharedByUser(userId)));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    private Integer getUserId(Authentication authentication) {
        String username = authentication.getName();
        return userRepository.findByUsername(username)
                .map(User::getId)
                .orElseThrow(() -> new RuntimeException("User not found: " + username));
    }
}
