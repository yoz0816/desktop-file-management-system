package com.filemanagement.dao;

import com.filemanagement.database.DatabaseConnection;
import com.filemanagement.model.FileCategory;
import com.filemanagement.model.FileRecord;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Data Access Object for user-starred / favorite files.
 * Manages the `favorites` table in MySQL.
 */
public class FavoriteDao {

    public FavoriteDao() {
        ensureTableExists();
    }

    /**
     * Ensures the favorites table exists in MySQL.
     */
    public void ensureTableExists() {
        String sql = "CREATE TABLE IF NOT EXISTS favorites (" +
                "  favorite_id INT NOT NULL AUTO_INCREMENT PRIMARY KEY," +
                "  user_id INT NOT NULL," +
                "  file_id INT NOT NULL," +
                "  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP," +
                "  UNIQUE KEY uq_user_file (user_id, file_id)," +
                "  CONSTRAINT fk_fav_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE," +
                "  CONSTRAINT fk_fav_file FOREIGN KEY (file_id) REFERENCES files(id) ON DELETE CASCADE," +
                "  INDEX idx_fav_user (user_id)," +
                "  INDEX idx_fav_file (file_id)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci";

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        } catch (SQLException e) {
            System.err.println("Note: could not auto-create favorites table: " + e.getMessage());
        }
    }

    /**
     * Adds a file to user favorites.
     */
    public boolean addFavorite(int userId, int fileId) throws SQLException {
        String sql = "INSERT INTO favorites (user_id, file_id) VALUES (?, ?) " +
                     "ON DUPLICATE KEY UPDATE created_at = CURRENT_TIMESTAMP";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, fileId);
            return stmt.executeUpdate() > 0;
        }
    }

    /**
     * Removes a file from user favorites.
     */
    public boolean removeFavorite(int userId, int fileId) throws SQLException {
        String sql = "DELETE FROM favorites WHERE user_id = ? AND file_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, fileId);
            return stmt.executeUpdate() > 0;
        }
    }

    /**
     * Checks if a file is favorited by a user.
     */
    public boolean isFavorite(int userId, int fileId) throws SQLException {
        String sql = "SELECT 1 FROM favorites WHERE user_id = ? AND file_id = ? LIMIT 1";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, fileId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Toggles favorite status for a file.
     * @return true if the file is now favorited, false if removed.
     */
    public boolean toggleFavorite(int userId, int fileId) throws SQLException {
        if (isFavorite(userId, fileId)) {
            removeFavorite(userId, fileId);
            return false;
        } else {
            addFavorite(userId, fileId);
            return true;
        }
    }

    /**
     * Returns a set of all file IDs favorited by the given user.
     */
    public Set<Integer> getFavoriteFileIds(int userId) throws SQLException {
        Set<Integer> set = new HashSet<>();
        String sql = "SELECT file_id FROM favorites WHERE user_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    set.add(rs.getInt("file_id"));
                }
            }
        }
        return set;
    }

    /**
     * Retrieves all active files favorited by the specified user.
     */
    public List<FileRecord> findFavoritesByUser(int userId) throws SQLException {
        List<FileRecord> list = new ArrayList<>();
        String sql = "SELECT f.*, u.full_name AS owner_name " +
                     "FROM favorites fav " +
                     "JOIN files f ON fav.file_id = f.id " +
                     "LEFT JOIN users u ON f.owner_id = u.id " +
                     "WHERE fav.user_id = ? AND f.is_deleted = 0 " +
                     "ORDER BY fav.created_at DESC";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    FileRecord f = new FileRecord();
                    f.setId(rs.getInt("id"));
                    f.setFilename(rs.getString("filename"));
                    f.setStoragePath(rs.getString("storage_path"));
                    f.setFileType(rs.getString("file_type"));
                    f.setFileCategory(FileCategory.valueOf(rs.getString("file_category")));
                    f.setFileSize(rs.getLong("file_size"));
                    int folder = rs.getInt("folder_id");
                    f.setFolderId(rs.wasNull() ? null : folder);
                    f.setOwnerId(rs.getInt("owner_id"));
                    f.setOwnerName(rs.getString("owner_name"));
                    f.setDeleted(rs.getBoolean("is_deleted"));
                    f.setChecksum(rs.getString("checksum"));
                    f.setCreatedAt(rs.getTimestamp("created_at"));
                    f.setUpdatedAt(rs.getTimestamp("updated_at"));
                    list.add(f);
                }
            }
        }
        return list;
    }
}
