package com.filemanagement.server.service;

import com.filemanagement.server.entity.Backup;
import com.filemanagement.server.repository.BackupRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.zip.*;

/**
 * Service for managing database and file storage backups.
 */
@Service
public class BackupService {

    private final BackupRepository backupRepository;

    @Value("${file.storage.base-path:./storage}")
    private String storagePath;

    public BackupService(BackupRepository backupRepository) {
        this.backupRepository = backupRepository;
    }

    /**
     * List all backups, ordered by creation date descending.
     */
    public List<Backup> getAllBackups() {
        return backupRepository.findAllByOrderByCreatedAtDesc();
    }

    /**
     * List backups created by a specific user.
     */
    public List<Backup> getBackupsByUser(Integer userId) {
        return backupRepository.findByCreatedByOrderByCreatedAtDesc(userId);
    }

    /**
     * Get a single backup by ID.
     */
    public Backup getBackupById(Integer id) {
        return backupRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Backup not found with id: " + id));
    }

    /**
     * Create a storage backup (zip of all stored files).
     */
    public Backup createStorageBackup(Integer userId) {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        String backupName = "storage_backup_" + timestamp + ".zip";
        String backupDir = storagePath + "/backups";
        String backupPath = backupDir + "/" + backupName;

        // Create backup directory
        try {
            Files.createDirectories(Path.of(backupDir));
        } catch (IOException e) {
            throw new RuntimeException("Failed to create backup directory", e);
        }

        Backup backup = new Backup();
        backup.setBackupName(backupName);
        backup.setBackupPath(backupPath);
        backup.setBackupType(Backup.BackupType.STORAGE);
        backup.setStatus(Backup.BackupStatus.IN_PROGRESS);
        backup.setCreatedBy(userId);
        backup.setCreatedAt(LocalDateTime.now());
        backup.setBackupSize(0L);
        backupRepository.save(backup);

        try {
            long size = createZipBackup(storagePath, backupPath);
            backup.setBackupSize(size);
            backup.setStatus(Backup.BackupStatus.COMPLETED);
        } catch (IOException e) {
            backup.setStatus(Backup.BackupStatus.FAILED);
            backupRepository.save(backup);
            throw new RuntimeException("Backup creation failed: " + e.getMessage(), e);
        }

        return backupRepository.save(backup);
    }

    /**
     * Delete a backup record and its file.
     */
    public void deleteBackup(Integer backupId) {
        Backup backup = getBackupById(backupId);
        try {
            Files.deleteIfExists(Path.of(backup.getBackupPath()));
        } catch (IOException e) {
            System.err.println("Warning: Could not delete backup file: " + backup.getBackupPath());
        }
        backupRepository.delete(backup);
    }

    /**
     * Get the backup file path for downloading.
     */
    public Path getBackupFilePath(Integer backupId) {
        Backup backup = getBackupById(backupId);
        Path path = Path.of(backup.getBackupPath());
        if (!Files.exists(path)) {
            throw new RuntimeException("Backup file not found on disk: " + backup.getBackupPath());
        }
        return path;
    }

    /**
     * Create a ZIP archive of the storage directory.
     */
    private long createZipBackup(String sourceDir, String zipPath) throws IOException {
        Path source = Path.of(sourceDir);
        Path backupsDir = Path.of(sourceDir, "backups");

        try (FileOutputStream fos = new FileOutputStream(zipPath);
             ZipOutputStream zos = new ZipOutputStream(fos)) {

            Files.walk(source)
                    .filter(Files::isRegularFile)
                    .filter(p -> !p.startsWith(backupsDir)) // Exclude backups dir from archive
                    .forEach(path -> {
                        try {
                            String entryName = source.relativize(path).toString().replace('\\', '/');
                            zos.putNextEntry(new ZipEntry(entryName));
                            Files.copy(path, zos);
                            zos.closeEntry();
                        } catch (IOException e) {
                            throw new UncheckedIOException(e);
                        }
                    });
        }

        return Files.size(Path.of(zipPath));
    }
}
