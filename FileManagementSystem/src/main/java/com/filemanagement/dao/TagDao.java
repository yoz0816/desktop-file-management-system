package com.filemanagement.dao;

import com.filemanagement.database.DatabaseConnection;
import com.filemanagement.model.Tag;

import java.sql.*;
import java.util.*;

/**
 * Data Access Object for tags and file-tag associations.
 * Manages the `tags` and `file_tags` tables in MySQL.
 */
public class TagDao {

    public TagDao() {
        ensureTableExists();
    }

    /**
     * Ensures tags and file_tags tables exist in MySQL.
     */
    public void ensureTableExists() {
        String sqlTags = "CREATE TABLE IF NOT EXISTS tags (" +
                "  tag_id INT NOT NULL AUTO_INCREMENT PRIMARY KEY," +
                "  user_id INT NOT NULL," +
                "  name VARCHAR(50) NOT NULL," +
                "  color VARCHAR(20) NOT NULL DEFAULT '#3b82f6'," +
                "  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP," +
                "  UNIQUE KEY uq_user_tag_name (user_id, name)," +
                "  CONSTRAINT fk_tag_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE," +
                "  INDEX idx_tag_user (user_id)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci";

        String sqlFileTags = "CREATE TABLE IF NOT EXISTS file_tags (" +
                "  file_id INT NOT NULL," +
                "  tag_id INT NOT NULL," +
                "  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP," +
                "  PRIMARY KEY (file_id, tag_id)," +
                "  CONSTRAINT fk_ft_file FOREIGN KEY (file_id) REFERENCES files(id) ON DELETE CASCADE," +
                "  CONSTRAINT fk_ft_tag FOREIGN KEY (tag_id) REFERENCES tags(tag_id) ON DELETE CASCADE," +
                "  INDEX idx_ft_tag (tag_id)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci";

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(sqlTags);
            stmt.execute(sqlFileTags);
        } catch (SQLException e) {
            System.err.println("Note: could not auto-create tags/file_tags tables: " + e.getMessage());
        }
    }

    /**
     * Creates a new tag for the user. Returns tagId.
     */
    public int createTag(int userId, String name, String color) throws SQLException {
        String sql = "INSERT INTO tags (user_id, name, color) VALUES (?, ?, ?) " +
                     "ON DUPLICATE KEY UPDATE color = VALUES(color)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, userId);
            stmt.setString(2, name.trim());
            stmt.setString(3, color != null ? color : "#3b82f6");
            stmt.executeUpdate();
            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return -1;
    }

    /**
     * Deletes a user tag.
     */
    public boolean deleteTag(int userId, int tagId) throws SQLException {
        String sql = "DELETE FROM tags WHERE user_id = ? AND tag_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, tagId);
            return stmt.executeUpdate() > 0;
        }
    }

    /**
     * Updates an existing tag's name and color.
     */
    public boolean updateTag(int userId, int tagId, String name, String color) throws SQLException {
        String sql = "UPDATE tags SET name = ?, color = ? WHERE user_id = ? AND tag_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, name.trim());
            stmt.setString(2, color != null ? color : "#3b82f6");
            stmt.setInt(3, userId);
            stmt.setInt(4, tagId);
            return stmt.executeUpdate() > 0;
        }
    }

    /**
     * Finds all tags created by a user.
     */
    public List<Tag> findTagsByUser(int userId) throws SQLException {
        if (com.filemanagement.api.ApiClient.getInstance().isAuthenticated()) {
            try {
                return new com.filemanagement.api.TagApiService().getUserTags();
            } catch (Exception e) {
                System.err.println("[TagDao] API fallback: " + e.getMessage());
            }
        }
        List<Tag> list = new ArrayList<>();
        String sql = "SELECT * FROM tags WHERE user_id = ? ORDER BY name ASC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(new Tag(
                        rs.getInt("tag_id"),
                        rs.getInt("user_id"),
                        rs.getString("name"),
                        rs.getString("color"),
                        rs.getTimestamp("created_at")
                    ));
                }
            }
        }
        return list;
    }

    /**
     * Assigns a tag to a file.
     */
    public boolean assignTagToFile(int fileId, int tagId) throws SQLException {
        String sql = "INSERT IGNORE INTO file_tags (file_id, tag_id) VALUES (?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, fileId);
            stmt.setInt(2, tagId);
            return stmt.executeUpdate() > 0;
        }
    }

    /**
     * Removes a tag from a file.
     */
    public boolean removeTagFromFile(int fileId, int tagId) throws SQLException {
        String sql = "DELETE FROM file_tags WHERE file_id = ? AND tag_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, fileId);
            stmt.setInt(2, tagId);
            return stmt.executeUpdate() > 0;
        }
    }

    /**
     * Retrieves all tags associated with a specific file.
     */
    public List<Tag> getTagsForFile(int fileId) throws SQLException {
        List<Tag> list = new ArrayList<>();
        String sql = "SELECT t.* FROM tags t " +
                     "JOIN file_tags ft ON t.tag_id = ft.tag_id " +
                     "WHERE ft.file_id = ? ORDER BY t.name ASC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, fileId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(new Tag(
                        rs.getInt("tag_id"),
                        rs.getInt("user_id"),
                        rs.getString("name"),
                        rs.getString("color"),
                        rs.getTimestamp("created_at")
                    ));
                }
            }
        }
        return list;
    }

    /**
     * Retrieves all tags for a list of file IDs in a single batch query.
     */
    public Map<Integer, List<Tag>> getTagsMapForFiles(List<Integer> fileIds) throws SQLException {
        Map<Integer, List<Tag>> map = new HashMap<>();
        if (fileIds == null || fileIds.isEmpty()) return map;

        StringBuilder sb = new StringBuilder();
        sb.append("SELECT ft.file_id, t.* FROM tags t ")
          .append("JOIN file_tags ft ON t.tag_id = ft.tag_id WHERE ft.file_id IN (");
        for (int i = 0; i < fileIds.size(); i++) {
            sb.append(i == 0 ? "?" : ", ?");
        }
        sb.append(") ORDER BY t.name ASC");

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sb.toString())) {
            for (int i = 0; i < fileIds.size(); i++) {
                stmt.setInt(i + 1, fileIds.get(i));
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    int fileId = rs.getInt("file_id");
                    Tag t = new Tag(
                        rs.getInt("tag_id"),
                        rs.getInt("user_id"),
                        rs.getString("name"),
                        rs.getString("color"),
                        rs.getTimestamp("created_at")
                    );
                    map.computeIfAbsent(fileId, k -> new ArrayList<>()).add(t);
                }
            }
        }
        return map;
    }

    /**
     * Retrieves all file IDs that have a specific tag assigned.
     */
    public Set<Integer> getFileIdsForTag(int tagId) throws SQLException {
        Set<Integer> set = new HashSet<>();
        String sql = "SELECT file_id FROM file_tags WHERE tag_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, tagId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    set.add(rs.getInt("file_id"));
                }
            }
        }
        return set;
    }

    /**
     * Removes all tag associations for a file.
     */
    public boolean removeAllTagsFromFile(int fileId) throws SQLException {
        String sql = "DELETE FROM file_tags WHERE file_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, fileId);
            return stmt.executeUpdate() >= 0;
        }
    }

    /**
     * Sets exact tags for a file (removes existing, assigns new).
     */
    public void setFileTags(int fileId, List<Integer> tagIds) throws SQLException {
        removeAllTagsFromFile(fileId);
        if (tagIds == null || tagIds.isEmpty()) return;
        String sql = "INSERT IGNORE INTO file_tags (file_id, tag_id) VALUES (?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            for (Integer tagId : tagIds) {
                stmt.setInt(1, fileId);
                stmt.setInt(2, tagId);
                stmt.addBatch();
            }
            stmt.executeBatch();
        }
    }

    /**
     * Returns a map of tagId -> count of associated files for a specific user.
     */
    public Map<Integer, Integer> getTagUsageCounts(int userId) throws SQLException {
        Map<Integer, Integer> counts = new HashMap<>();
        String sql = "SELECT t.tag_id, COUNT(ft.file_id) as file_count " +
                     "FROM tags t " +
                     "LEFT JOIN file_tags ft ON t.tag_id = ft.tag_id " +
                     "WHERE t.user_id = ? " +
                     "GROUP BY t.tag_id";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    counts.put(rs.getInt("tag_id"), rs.getInt("file_count"));
                }
            }
        }
        return counts;
    }
}
