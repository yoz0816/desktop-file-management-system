package com.filemanagement.server.controller;

import com.filemanagement.server.dto.ApiResponse;
import com.filemanagement.server.dto.FolderDto;
import com.filemanagement.server.entity.User;
import com.filemanagement.server.repository.UserRepository;
import com.filemanagement.server.service.FolderService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST controller for folder operations.
 */
@RestController
@RequestMapping("/api/folders")
public class FolderController {

    private final FolderService folderService;
    private final UserRepository userRepository;

    public FolderController(FolderService folderService, UserRepository userRepository) {
        this.folderService = folderService;
        this.userRepository = userRepository;
    }

    /**
     * GET /api/folders?parentId=X
     * List folders (root if no parentId).
     */
    @GetMapping
    public ResponseEntity<?> listFolders(
            @RequestParam(value = "parentId", required = false) Integer parentId,
            Authentication authentication) {
        Integer userId = getUserId(authentication);
        List<FolderDto> folders = folderService.listFolders(userId, parentId);
        return ResponseEntity.ok(folders);
    }

    /**
     * GET /api/folders/{id}
     * Get a specific folder.
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getFolder(@PathVariable Integer id) {
        FolderDto folder = folderService.getFolder(id);
        return ResponseEntity.ok(folder);
    }

    /**
     * POST /api/folders
     * Create a new folder.
     */
    @PostMapping
    public ResponseEntity<?> createFolder(
            @RequestBody Map<String, Object> body,
            Authentication authentication) {
        try {
            Integer userId = getUserId(authentication);
            String name = (String) body.get("name");
            Integer parentId = body.get("parentId") != null
                    ? Integer.parseInt(body.get("parentId").toString()) : null;

            FolderDto result = folderService.createFolder(name, parentId, userId);
            return ResponseEntity.ok(ApiResponse.ok("Folder created", result));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * PUT /api/folders/{id}/rename
     * Rename a folder.
     */
    @PutMapping("/{id}/rename")
    public ResponseEntity<?> renameFolder(
            @PathVariable Integer id,
            @RequestBody Map<String, String> body,
            Authentication authentication) {
        try {
            Integer userId = getUserId(authentication);
            FolderDto result = folderService.renameFolder(id, body.get("newName"), userId);
            return ResponseEntity.ok(ApiResponse.ok("Folder renamed", result));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * DELETE /api/folders/{id}
     * Soft-delete a folder (move to trash).
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteFolder(
            @PathVariable Integer id,
            Authentication authentication) {
        try {
            Integer userId = getUserId(authentication);
            folderService.deleteFolder(id, userId);
            return ResponseEntity.ok(ApiResponse.ok("Folder moved to trash"));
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
