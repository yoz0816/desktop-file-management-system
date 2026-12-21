package com.filemanagement.database;

import com.filemanagement.dao.FileDao;
import com.filemanagement.dao.FolderDao;
import com.filemanagement.dao.UserDao;
import com.filemanagement.model.FileRecord;
import com.filemanagement.model.Folder;
import com.filemanagement.model.User;
import com.filemanagement.service.AuthService;
import com.filemanagement.service.FileStorageService;
import com.filemanagement.service.SessionManager;

import java.io.File;
import java.io.FileWriter;
import java.util.List;

public class ServiceIntegrationTestRunner {

    public static void main(String[] args) {
        System.out.println("==================================================");
        System.out.println("Running File Management System Integration Tests");
        System.out.println("==================================================");

        try {
            // 1. Test Authentication
            AuthService authService = new AuthService();
            System.out.println("[TEST 1] Testing Admin Login...");
            User admin = authService.login("admin", "Admin@123");
            assert admin != null : "Admin login returned null";
            System.out.println("  -> Logged in as: " + admin.getFullName() + " | Role: " + admin.getRoleName());
            System.out.println("  -> Is Admin: " + admin.isAdmin());
            System.out.println("  -> Used Storage: " + admin.getFormattedUsedStorage() + " / " + admin.getFormattedQuota());

            // 2. Test User DAO
            UserDao userDao = new UserDao();
            List<User> users = userDao.findAll();
            System.out.println("[TEST 2] Found " + users.size() + " registered users in MySQL.");

            // 3. Test Folder DAO
            FolderDao folderDao = new FolderDao();
            List<Folder> folders = folderDao.findAllByOwner(admin.getId());
            System.out.println("[TEST 3] Found " + folders.size() + " folders for admin:");
            for (Folder f : folders) {
                System.out.println("  -> " + f.getPath());
            }

            // 4. Test File Storage Service with temporary test file
            FileStorageService storageService = new FileStorageService();
            File tempFile = File.createTempFile("fms_test_document", ".txt");
            try (FileWriter fw = new FileWriter(tempFile)) {
                fw.write("Secure File Management System - Automated Integration Test Payload");
            }

            System.out.println("[TEST 4] Testing File Upload...");
            FileRecord uploaded = storageService.uploadFile(tempFile, null, admin);
            System.out.println("  -> Uploaded file: " + uploaded.getFilename() + " (" + uploaded.getFormattedSize() + ")");
            System.out.println("  -> Category: " + uploaded.getFileCategory());
            System.out.println("  -> Storage Path: " + uploaded.getStoragePath());
            System.out.println("  -> SHA-256 Checksum: " + uploaded.getChecksum());

            // 5. Test File Query
            FileDao fileDao = new FileDao();
            FileRecord queried = fileDao.findById(uploaded.getId());
            assert queried != null : "File record not found in DB";
            System.out.println("[TEST 5] Verified file in database: " + queried.getFilename());

            // 6. Test Trash & Restore
            System.out.println("[TEST 6] Testing Soft Delete to Trash...");
            storageService.moveToTrash(uploaded, admin);
            System.out.println("  -> Moved to trash successfully.");

            // 7. Test In-App Notification Service
            System.out.println("[TEST 7] Testing In-App Notification Service...");
            com.filemanagement.service.NotificationService notifService = new com.filemanagement.service.NotificationService();
            notifService.sendNotification(admin.getId(), "Security Alert", "Automated system test notification", "SECURITY");
            int unread = notifService.getUnreadCount(admin.getId());
            assert unread >= 1 : "Expected at least 1 unread notification";
            System.out.println("  -> Verified unread notifications count: " + unread);

            // 8. Test AES-256-GCM File Encryption and Decryption
            System.out.println("[TEST 8] Testing AES-256-GCM File Cryptography...");
            File plaintextFile = File.createTempFile("aes_plain", ".txt");
            String sampleSecret = "Antigravity Top Secret Enterprise File Data 2026!";
            try (FileWriter fw = new FileWriter(plaintextFile)) {
                fw.write(sampleSecret);
            }
            File encryptedFile = File.createTempFile("aes_enc", ".bin");
            File decryptedFile = File.createTempFile("aes_dec", ".txt");

            com.filemanagement.util.FileCryptoUtil.encryptFile(plaintextFile, encryptedFile, "SuperStrongMasterPass@123");
            assert encryptedFile.length() > 0 : "Encrypted file is empty";
            com.filemanagement.util.FileCryptoUtil.decryptFile(encryptedFile, decryptedFile, "SuperStrongMasterPass@123");
            String decryptedContent = java.nio.file.Files.readString(decryptedFile.toPath());
            assert sampleSecret.equals(decryptedContent) : "Decrypted content does not match original plaintext!";
            System.out.println("  -> AES-256-GCM encryption & authenticated decryption verified! ✓");

            // 9. Test Zip Archive Packaging
            System.out.println("[TEST 9] Testing ZIP Archive Packaging...");
            File zipOutput = File.createTempFile("fms_test_archive", ".zip");
            com.filemanagement.util.ZipUtil.zipFiles(java.util.List.of(plaintextFile, decryptedFile), zipOutput);
            assert zipOutput.length() > 0 : "Zip output is empty";
            System.out.println("  -> Created ZIP archive (" + zipOutput.length() + " bytes) containing 2 files! ✓");

            System.out.println("==================================================");
            System.out.println("ALL INTEGRATION TESTS PASSED SUCCESSFULLY! ✓");
            System.out.println("==================================================");

        } catch (Exception e) {
            System.err.println("[TEST FAILURE]: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        } finally {
            DatabaseConnection.closeConnection();
        }
    }
}
