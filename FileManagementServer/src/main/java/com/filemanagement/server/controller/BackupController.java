package com.filemanagement.server.controller;

import com.filemanagement.server.dto.ApiResponse;
import com.filemanagement.server.entity.Backup;
import com.filemanagement.server.entity.User;
import com.filemanagement.server.repository.UserRepository;
import com.filemanagement.server.service.BackupService;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Path;
import java.util.List;

/**
 * REST controller for backup management.
 */
@RestController
@RequestMapping("/api/backups")
public class BackupController {

    private final BackupService backupService;
    private final UserRepository userRepository;

    public BackupController(BackupService backupService, UserRepository userRepository) {
        this.backupService = backupService;
        this.userRepository = userRepository;
    }

    /**
     * List all backups.
     */
    @GetMapping
    public ResponseEntity<List<Backup>> getAllBackups() {
        return ResponseEntity.ok(backupService.getAllBackups());
    }

    /**
     * List backups created by the authenticated user.
     */
    @GetMapping("/my")
    public ResponseEntity<List<Backup>> getMyBackups(Authentication auth) {
        User user = userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        return ResponseEntity.ok(backupService.getBackupsByUser(user.getId()));
    }

    /**
     * Create a new storage backup.
     */
    @PostMapping("/create")
    public ResponseEntity<Backup> createBackup(Authentication auth) {
        User user = userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
        Backup backup = backupService.createStorageBackup(user.getId());
        return ResponseEntity.ok(backup);
    }

    /**
     * Download a backup file.
     */
    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> downloadBackup(@PathVariable Integer id) {
        try {
            Path filePath = backupService.getBackupFilePath(id);
            Resource resource = new UrlResource(filePath.toUri());
            Backup backup = backupService.getBackupById(id);

            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=\"" + backup.getBackupName() + "\"")
                    .body(resource);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Delete a backup.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse> deleteBackup(@PathVariable Integer id) {
        backupService.deleteBackup(id);
        return ResponseEntity.ok(new ApiResponse(true, "Backup deleted successfully"));
    }
}
