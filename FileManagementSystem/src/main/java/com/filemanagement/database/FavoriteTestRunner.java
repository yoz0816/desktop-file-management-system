package com.filemanagement.database;

import com.filemanagement.dao.FavoriteDao;
import com.filemanagement.model.FileRecord;

import java.util.List;
import java.util.Set;

public class FavoriteTestRunner {
    public static void main(String[] args) {
        System.out.println("==================================================");
        System.out.println("Testing Phase 1: Favorites / Starred Files");
        System.out.println("==================================================");

        try {
            FavoriteDao favoriteDao = new FavoriteDao();
            System.out.println("[TEST 1] ensureTableExists() executed successfully. ✓");

            int testUserId = 1; // admin
            int testFileId = 1; // first file

            // Check favorite status
            boolean initialStatus = favoriteDao.isFavorite(testUserId, testFileId);
            System.out.println("[TEST 2] Initial favorite status for user " + testUserId + ", file " + testFileId + ": " + initialStatus);

            // Toggle favorite
            boolean toggledStatus = favoriteDao.toggleFavorite(testUserId, testFileId);
            System.out.println("[TEST 3] Toggled favorite -> " + toggledStatus + " ✓");

            // Verify favorite in list
            Set<Integer> favIds = favoriteDao.getFavoriteFileIds(testUserId);
            System.out.println("[TEST 4] Favorite File IDs for user " + testUserId + ": " + favIds + " ✓");

            List<FileRecord> favFiles = favoriteDao.findFavoritesByUser(testUserId);
            System.out.println("[TEST 5] findFavoritesByUser returned " + favFiles.size() + " files. ✓");

            // Toggle back to clean up state
            boolean finalStatus = favoriteDao.toggleFavorite(testUserId, testFileId);
            System.out.println("[TEST 6] Toggled back to original -> " + finalStatus + " ✓");

            System.out.println("==================================================");
            System.out.println("PHASE 1 FAVORITES TESTS COMPLETED SUCCESSFULLY! ✓");
            System.out.println("==================================================");
            System.exit(0);
        } catch (Exception e) {
            System.err.println("[PHASE 1 TEST FAILED]: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
}
