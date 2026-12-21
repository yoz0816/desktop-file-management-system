package com.filemanagement.server.service;

import com.filemanagement.server.entity.FileRecord;
import com.filemanagement.server.entity.FileVersion;
import com.filemanagement.server.repository.FileRepository;
import com.filemanagement.server.repository.FileVersionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Service for managing file versions.
 */
@Service
public class VersionService {

    private final FileVersionRepository versionRepository;
    private final FileRepository fileRepository;

    @Value("${file.storage.base-path:./storage}")
    private String storagePath;

    public VersionService(FileVersionRepository versionRepository, FileRepository fileRepository) {
        this.versionRepository = versionRepository;
        this.fileRepository = fileRepository;
    }

    /**
     * Get all versions of a file.
     */
    public List<FileVersion> getFileVersions(Integer fileId) {
        return versionRepository.findByFileIdOrderByVersionNumberDesc(fileId);
    }

    /**
     * Get a specific version.
     */
    public FileVersion getVersion(Integer versionId) {
        return versionRepository.findById(versionId)
                .orElseThrow(() -> new RuntimeException("Version not found: " + versionId));
    }

    /**
     * Get the file path for a specific version (for downloading).
     */
    public Path getVersionFilePath(Integer versionId) {
        FileVersion version = getVersion(versionId);
        Path path = Path.of(version.getStoragePath());
        if (!Files.exists(path)) {
            throw new RuntimeException("Version file not found on disk: " + version.getStoragePath());
        }
        return path;
    }

    /**
     * Create a new version when a file is updated.
     */
    public FileVersion createVersion(Integer fileId, MultipartFile file, String changeSummary, Integer userId) throws IOException {
        FileRecord fileRecord = fileRepository.findById(fileId)
                .orElseThrow(() -> new RuntimeException("File not found: " + fileId));

        // Get the next version number
        Integer maxVersion = versionRepository.findMaxVersionNumber(fileId);
        int nextVersion = (maxVersion != null ? maxVersion : 0) + 1;

        // Store the version file
        String versionDir = storagePath + "/versions/" + fileId;
        Files.createDirectories(Path.of(versionDir));
        String versionFileName = "v" + nextVersion + "_" + fileRecord.getFilename();
        Path versionPath = Path.of(versionDir, versionFileName);
        Files.copy(file.getInputStream(), versionPath, StandardCopyOption.REPLACE_EXISTING);

        // Calculate checksum
        String checksum = calculateChecksum(versionPath);

        // Create version record
        FileVersion version = new FileVersion();
        version.setFileId(fileId);
        version.setVersionNumber(nextVersion);
        version.setStoragePath(versionPath.toString());
        version.setFileSize(file.getSize());
        version.setChecksum(checksum);
        version.setChangeSummary(changeSummary);
        version.setCreatedBy(userId);
        version.setCreatedAt(LocalDateTime.now());

        return versionRepository.save(version);
    }

    /**
     * Restore a file to a specific version.
     */
    public FileVersion restoreVersion(Integer fileId, Integer versionNumber, Integer userId) throws IOException {
        FileVersion version = versionRepository.findByFileIdAndVersionNumber(fileId, versionNumber)
                .orElseThrow(() -> new RuntimeException("Version " + versionNumber + " not found for file " + fileId));

        FileRecord fileRecord = fileRepository.findById(fileId)
                .orElseThrow(() -> new RuntimeException("File not found: " + fileId));

        // Copy the version file back to the main storage location
        Path versionFilePath = Path.of(version.getStoragePath());
        Path mainFilePath = Path.of(fileRecord.getStoragePath());

        if (Files.exists(versionFilePath)) {
            Files.copy(versionFilePath, mainFilePath, StandardCopyOption.REPLACE_EXISTING);
            fileRecord.setFileSize(version.getFileSize());
            fileRecord.setUpdatedAt(LocalDateTime.now());
            fileRepository.save(fileRecord);
        }

        return version;
    }

    /**
     * Delete a specific version.
     */
    public void deleteVersion(Integer versionId) {
        FileVersion version = getVersion(versionId);
        try {
            Files.deleteIfExists(Path.of(version.getStoragePath()));
        } catch (IOException e) {
            System.err.println("Warning: Could not delete version file: " + version.getStoragePath());
        }
        versionRepository.delete(version);
    }

    /**
     * Calculate SHA-256 checksum for a file.
     */
    private String calculateChecksum(Path path) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] fileBytes = Files.readAllBytes(path);
            byte[] hashBytes = digest.digest(fileBytes);
            StringBuilder sb = new StringBuilder();
            for (byte b : hashBytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (IOException | NoSuchAlgorithmException e) {
            return null;
        }
    }
}
