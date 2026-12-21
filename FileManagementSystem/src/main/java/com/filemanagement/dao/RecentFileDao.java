package com.filemanagement.dao;

import com.filemanagement.database.DatabaseConnection;
import com.filemanagement.model.FileCategory;
import com.filemanagement.model.RecentFile;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for tracking and retrieving recently accessed files.
 * Manages the `recent_files` table in MySQL.
 */
public class RecentFileDao {

    public RecentFileDao() {
        ensureTableExists();
    }

    /**
     * Ensures the recent_files table exists in MySQL.
     */
    public void ensureTableExists() {
        String sql = "CREATE TABLE IF NOT EXISTS recent_files (" +
                "  recent_id INT NOT NULL AUTO_INCREMENT PRIMARY KEY," +
                "  user_id INT NOT NULL," +
                "  file_id INT NOT NULL," +
                "  action_type VARCHAR(30) NOT NULL," +
                "  accessed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP," +
                "  UNIQUE KEY uq_user_file_action (user_id, file_id, action_type)," +
                "  CONSTRAINT fk_recent_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE," +
                "  CONSTRAINT fk_recent_file FOREIGN KEY (file_id) REFERENCES files(id) ON DELETE CASCADE," +
                "  INDEX idx_recent_user_time (user_id, accessed_at DESC)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci";

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        } catch (SQLException e) {
            System.err.println("Note: could not auto-create recent_files table: " + e.getMessage());
        }
    }

    /**
     * Records or updates a file access event (OPENED, DOWNLOADED, MODIFIED).
     */
    public void recordAccess(int userId, int fileId, String actionType) {
        String sql = "INSERT INTO recent_files (user_id, file_id, action_type, accessed_at) " +
                     "VALUES (?, ?, ?, CURRENT_TIMESTAMP) " +
                     "ON DUPLICATE KEY UPDATE accessed_at = CURRENT_TIMESTAMP";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, fileId);
            stmt.setString(3, actionType.toUpperCase());
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Could not record file access: " + e.getMessage());
        }
    }

    /**
     * Retrieves the most recently accessed files for a user.
     */
    public List<RecentFile> findByUser(int userId, int limit) throws SQLException {
        List<RecentFile> list = new ArrayList<>();
        String sql = "SELECT r.recent_id, r.user_id, r.file_id, r.action_type, r.accessed_at, " +
                     "       f.filename, f.storage_path, f.file_type, f.file_category, f.file_size, " +
                     "       u.full_name AS owner_name " +
                     "FROM recent_files r " +
                     "JOIN files f ON r.file_id = f.id " +
                     "LEFT JOIN users u ON f.owner_id = u.id " +
                     "WHERE r.user_id = ? AND f.is_deleted = 0 " +
                     "ORDER BY r.accessed_at DESC " +
                     "LIMIT ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, limit > 0 ? limit : 50);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    RecentFile rf = new RecentFile();
                    rf.setRecentId(rs.getInt("recent_id"));
                    rf.setUserId(rs.getInt("user_id"));
                    rf.setFileId(rs.getInt("file_id"));
                    rf.setActionType(rs.getString("action_type"));
                    rf.setAccessedAt(rs.getTimestamp("accessed_at"));
                    rf.setFilename(rs.getString("filename"));
                    rf.setStoragePath(rs.getString("storage_path"));
                    rf.setFileType(rs.getString("file_type"));
                    rf.setFileCategory(FileCategory.valueOf(rs.getString("file_category")));
                    rf.setFileSize(rs.getLong("file_size"));
                    rf.setOwnerName(rs.getString("owner_name"));
                    list.add(rf);
                }
            }
        }
        return list;
    }

    /**
     * Clears recent history for a user.
     */
    public boolean clearByUser(int userId) throws SQLException {
        String sql = "DELETE FROM recent_files WHERE user_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            return stmt.executeUpdate() > 0;
        }
    }
}
