package com.filemanagement.server.controller;

import com.filemanagement.server.dto.ApiResponse;
import com.filemanagement.server.dto.FileDto;
import com.filemanagement.server.entity.FileRecord;
import com.filemanagement.server.entity.User;
import com.filemanagement.server.repository.UserRepository;
import com.filemanagement.server.service.FileService;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.MalformedURLException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * REST controller for file operations.
 * All endpoints require JWT authentication.
 */
@RestController
@RequestMapping("/api/files")
public class FileController {

    private final FileService fileService;
    private final UserRepository userRepository;

    public FileController(FileService fileService, UserRepository userRepository) {
        this.fileService = fileService;
        this.userRepository = userRepository;
    }

    /**
     * POST /api/files/upload
     * Upload a file with optional folder placement.
     */
    @PostMapping("/upload")
    public ResponseEntity<?> uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "folderId", required = false) Integer folderId,
            Authentication authentication) {
        try {
            Integer userId = getUserId(authentication);
            FileDto result = fileService.uploadFile(file, folderId, userId);
            return ResponseEntity.ok(ApiResponse.ok("File uploaded successfully", result));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * GET /api/files/download/{id}
     * Download or preview a file by ID.
     */
    @GetMapping("/download/{id}")
    public ResponseEntity<?> downloadFile(
            @PathVariable Integer id,
            @RequestParam(value = "preview", defaultValue = "false") boolean preview,
            Authentication authentication) {
        try {
            Integer userId = getUserId(authentication);
            Path filePath = fileService.getFilePath(id, userId, preview);
            FileRecord record = fileService.getFileRecord(id);

            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists()) {
                return ResponseEntity.notFound().build();
            }

            MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;
            if (record.getFileType() != null && !record.getFileType().isBlank()) {
                try {
                    mediaType = MediaType.parseMediaType(record.getFileType());
                } catch (Exception ignored) {}
            }

            String disposition = (preview ? "inline" : "attachment") + "; filename=\"" + record.getFilename() + "\"";

            return ResponseEntity.ok()
                    .contentType(mediaType)
                    .header(HttpHeaders.CONTENT_DISPOSITION, disposition)
                    .body(resource);
        } catch (MalformedURLException e) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Invalid file path"));
        } catch (Exception e) {
            String msg = e.getMessage() != null ? e.getMessage() : "Access denied";
            if (msg.toLowerCase().contains("denied")) {
                return ResponseEntity.status(org.springframework.http.HttpStatus.FORBIDDEN)
                        .body(ApiResponse.error(msg));
            }
            return ResponseEntity.badRequest().body(ApiResponse.error(msg));
        }
    }

    /**
     * GET /api/files?folderId=X
     * List files in a folder (or root files if folderId is omitted).
     */
    @GetMapping
    public ResponseEntity<?> listFiles(
            @RequestParam(value = "folderId", required = false) Integer folderId,
            Authentication authentication) {
        Integer userId = getUserId(authentication);
        List<FileDto> files = fileService.listFiles(userId, folderId);
        return ResponseEntity.ok(files);
    }

    /**
     * GET /api/files/search?q=query
     * Search files by filename.
     */
    @GetMapping("/search")
    public ResponseEntity<?> searchFiles(
            @RequestParam("q") String query,
            Authentication authentication) {
        Integer userId = getUserId(authentication);
        List<FileDto> files = fileService.searchFiles(userId, query);
        return ResponseEntity.ok(files);
    }

    /**
     * GET /api/files/category/{category}
     * Filter files by category (DOCUMENTS, IMAGES, VIDEOS, PDF, SPREADSHEETS, OTHER).
     */
    @GetMapping("/category/{category}")
    public ResponseEntity<?> filterByCategory(
            @PathVariable String category,
            Authentication authentication) {
        Integer userId = getUserId(authentication);
        List<FileDto> files = fileService.filterByCategory(userId, category);
        return ResponseEntity.ok(files);
    }

    /**
     * PUT /api/files/{id}/rename
     * Rename a file.
     */
    @PutMapping("/{id}/rename")
    public ResponseEntity<?> renameFile(
            @PathVariable Integer id,
            @RequestBody Map<String, String> body,
            Authentication authentication) {
        try {
            Integer userId = getUserId(authentication);
            String newName = body.get("newName");
            FileDto result = fileService.renameFile(id, newName, userId);
            return ResponseEntity.ok(ApiResponse.ok("File renamed", result));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * DELETE /api/files/{id}
     * Soft-delete a file (move to trash).
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteFile(
            @PathVariable Integer id,
            Authentication authentication) {
        try {
            Integer userId = getUserId(authentication);
            fileService.deleteFile(id, userId);
            return ResponseEntity.ok(ApiResponse.ok("File moved to trash"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * POST /api/files/{id}/restore
     * Restore a file from trash.
     */
    @PostMapping("/{id}/restore")
    public ResponseEntity<?> restoreFile(
            @PathVariable Integer id,
            Authentication authentication) {
        try {
            Integer userId = getUserId(authentication);
            FileDto result = fileService.restoreFile(id, userId);
            return ResponseEntity.ok(ApiResponse.ok("File restored", result));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * PUT /api/files/{id}/expiration
     * Set or clear auto-archive expiration date/time on a file.
     */
    @PutMapping("/{id}/expiration")
    public ResponseEntity<?> setExpiration(
            @PathVariable Integer id,
            @RequestBody Map<String, String> body,
            Authentication authentication) {
        try {
            Integer userId = getUserId(authentication);
            String expStr = body != null ? body.get("expiresAt") : null;
            java.time.LocalDateTime expiresAt = (expStr != null && !expStr.isBlank())
                    ? java.time.LocalDateTime.parse(expStr.trim())
                    : null;
            FileDto result = fileService.setExpiration(id, expiresAt, userId);
            return ResponseEntity.ok(ApiResponse.ok("File expiration updated", result));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * POST /api/files/archive-expired
     * Manually trigger archiving of any currently expired files.
     */
    @PostMapping("/archive-expired")
    public ResponseEntity<?> triggerArchiveExpired() {
        int archived = fileService.archiveExpiredFiles();
        return ResponseEntity.ok(ApiResponse.ok("Archived " + archived + " expired file(s)", archived));
    }

    /**
     * GET /api/files/storage-stats
     * Get storage usage stats for the current user.
     */
    @GetMapping("/storage-stats")
    public ResponseEntity<?> getStorageStats(Authentication authentication) {
        Integer userId = getUserId(authentication);
        Map<String, Object> stats = fileService.getStorageStats(userId);
        return ResponseEntity.ok(stats);
    }

    /**
     * Helper: extract user ID from Spring Security Authentication.
     */
    private Integer getUserId(Authentication authentication) {
        String username = authentication.getName();
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found: " + username));
        return user.getId();
    }
}
