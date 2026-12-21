package com.filemanagement.dao;

import com.filemanagement.database.DatabaseConnection;
import com.filemanagement.model.FileCategory;
import com.filemanagement.model.FileRecord;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class FileDao {

    public FileRecord findById(int id) throws SQLException {
        String sql = "SELECT f.*, u.full_name as owner_name, fo.name as folder_name " +
                     "FROM files f " +
                     "JOIN users u ON f.owner_id = u.id " +
                     "LEFT JOIN folders fo ON f.folder_id = fo.id " +
                     "WHERE f.id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapFile(rs);
                }
            }
        }
        return null;
    }

    public List<FileRecord> findByFolder(Integer folderId, int ownerId) throws SQLException {
        if (com.filemanagement.api.ApiClient.getInstance().isAuthenticated()) {
            try {
                return new com.filemanagement.api.FileApiService().listFiles(folderId);
            } catch (Exception e) {
                System.err.println("[FileDao] REST API listFiles error: " + e.getMessage());
            }
        }
        List<FileRecord> list = new ArrayList<>();
        String sql = folderId == null
            ? "SELECT f.*, u.full_name as owner_name, fo.name as folder_name FROM files f " +
              "JOIN users u ON f.owner_id = u.id LEFT JOIN folders fo ON f.folder_id = fo.id " +
              "WHERE f.owner_id = ? AND f.folder_id IS NULL AND f.is_deleted = FALSE ORDER BY f.filename ASC"
            : "SELECT f.*, u.full_name as owner_name, fo.name as folder_name FROM files f " +
              "JOIN users u ON f.owner_id = u.id LEFT JOIN folders fo ON f.folder_id = fo.id " +
              "WHERE f.owner_id = ? AND f.folder_id = ? AND f.is_deleted = FALSE ORDER BY f.filename ASC";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, ownerId);
            if (folderId != null) {
                stmt.setInt(2, folderId);
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapFile(rs));
                }
            }
        }
        return list;
    }

    public List<FileRecord> findByCategory(FileCategory category, int ownerId) throws SQLException {
        if (com.filemanagement.api.ApiClient.getInstance().isAuthenticated()) {
            try {
                return new com.filemanagement.api.FileApiService().filterByCategory(category != null ? category.name() : "OTHER");
            } catch (Exception e) {
                System.err.println("[FileDao] REST API findByCategory error: " + e.getMessage());
            }
        }
        List<FileRecord> list = new ArrayList<>();
        String sql = "SELECT f.*, u.full_name as owner_name, fo.name as folder_name FROM files f " +
                     "JOIN users u ON f.owner_id = u.id LEFT JOIN folders fo ON f.folder_id = fo.id " +
                     "WHERE f.owner_id = ? AND f.file_category = ? AND f.is_deleted = FALSE ORDER BY f.filename ASC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, ownerId);
            stmt.setString(2, category.name());
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapFile(rs));
                }
            }
        }
        return list;
    }

    public List<FileRecord> findAllByOwner(int ownerId) throws SQLException {
        if (com.filemanagement.api.ApiClient.getInstance().isAuthenticated()) {
            try {
                return new com.filemanagement.api.FileApiService().listFiles(null);
            } catch (Exception e) {
                System.err.println("[FileDao] REST API findAllByOwner error: " + e.getMessage());
            }
        }
        List<FileRecord> list = new ArrayList<>();
        String sql = "SELECT f.*, u.full_name as owner_name, fo.name as folder_name FROM files f " +
                     "JOIN users u ON f.owner_id = u.id LEFT JOIN folders fo ON f.folder_id = fo.id " +
                     "WHERE f.owner_id = ? AND f.is_deleted = FALSE ORDER BY f.created_at DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, ownerId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapFile(rs));
                }
            }
        }
        return list;
    }

    public List<FileRecord> findSharedWithUser(int userId) throws SQLException {
        if (com.filemanagement.api.ApiClient.getInstance().isAuthenticated()) {
            try {
                return new com.filemanagement.api.SharingApiService().getSharedWithMeFiles();
            } catch (Exception e) {
                System.err.println("[FileDao] REST API findSharedWithUser error: " + e.getMessage());
            }
        }
        List<FileRecord> list = new ArrayList<>();
        String sql = "SELECT f.*, u.full_name as owner_name, fo.name as folder_name FROM files f " +
                     "JOIN users u ON f.owner_id = u.id LEFT JOIN folders fo ON f.folder_id = fo.id " +
                     "JOIN file_sharing fs ON f.id = fs.file_id " +
                     "WHERE fs.shared_with_user_id = ? AND fs.status = 'ACTIVE' AND f.is_deleted = FALSE ORDER BY fs.shared_at DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapFile(rs));
                }
            }
        }
        return list;
    }

    public List<FileRecord> searchFiles(int userId, String keyword) throws SQLException {
        if (com.filemanagement.api.ApiClient.getInstance().isAuthenticated()) {
            try {
                return new com.filemanagement.api.FileApiService().searchFiles(keyword);
            } catch (Exception e) {
                System.err.println("[FileDao] REST API searchFiles error: " + e.getMessage());
            }
        }
        List<FileRecord> list = new ArrayList<>();
        String sql = "SELECT f.*, u.full_name as owner_name, fo.name as folder_name FROM files f " +
                     "JOIN users u ON f.owner_id = u.id LEFT JOIN folders fo ON f.folder_id = fo.id " +
                     "WHERE (f.owner_id = ? OR f.id IN (SELECT file_id FROM file_sharing WHERE shared_with_user_id = ? AND status = 'ACTIVE')) " +
                     "AND f.is_deleted = FALSE AND (f.filename LIKE ? OR f.file_type LIKE ?) ORDER BY f.filename ASC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, userId);
            String term = "%" + keyword + "%";
            stmt.setString(3, term);
            stmt.setString(4, term);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapFile(rs));
                }
            }
        }
        return list;
    }

    public boolean createFile(FileRecord file) throws SQLException {
        String sql = "INSERT INTO files (filename, storage_path, file_type, file_category, file_size, folder_id, owner_id, is_deleted, checksum) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, FALSE, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, file.getFilename());
            stmt.setString(2, file.getStoragePath());
            stmt.setString(3, file.getFileType());
            stmt.setString(4, file.getFileCategory().name());
            stmt.setLong(5, file.getFileSize());
            if (file.getFolderId() != null) {
                stmt.setInt(6, file.getFolderId());
            } else {
                stmt.setNull(6, Types.INTEGER);
            }
            stmt.setInt(7, file.getOwnerId());
            stmt.setString(8, file.getChecksum());
            int affected = stmt.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = stmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        file.setId(rs.getInt(1));
                    }
                }
                return true;
            }
        }
        return false;
    }

    public boolean renameFile(int fileId, String newName) throws SQLException {
        String sql = "UPDATE files SET filename = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, newName);
            stmt.setInt(2, fileId);
            return stmt.executeUpdate() > 0;
        }
    }

    public boolean moveFile(int fileId, Integer folderId) throws SQLException {
        String sql = "UPDATE files SET folder_id = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            if (folderId != null) {
                stmt.setInt(1, folderId);
            } else {
                stmt.setNull(1, Types.INTEGER);
            }
            stmt.setInt(2, fileId);
            return stmt.executeUpdate() > 0;
        }
    }

    public boolean softDeleteFile(int fileId) throws SQLException {
        String sql = "UPDATE files SET is_deleted = TRUE WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, fileId);
            return stmt.executeUpdate() > 0;
        }
    }

    public boolean restoreFile(int fileId) throws SQLException {
        String sql = "UPDATE files SET is_deleted = FALSE WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, fileId);
            return stmt.executeUpdate() > 0;
        }
    }

    public boolean deletePermanent(int fileId) throws SQLException {
        String sql = "DELETE FROM files WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, fileId);
            return stmt.executeUpdate() > 0;
        }
    }

    public int countByUser(int ownerId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM files WHERE owner_id = ? AND is_deleted = FALSE";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, ownerId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        return 0;
    }

    public List<FileRecord> findRecentByUser(int ownerId, int limit) throws SQLException {
        List<FileRecord> list = new ArrayList<>();
        String sql = "SELECT f.*, u.full_name as owner_name, fo.name as folder_name FROM files f " +
                     "JOIN users u ON f.owner_id = u.id LEFT JOIN folders fo ON f.folder_id = fo.id " +
                     "WHERE f.owner_id = ? AND f.is_deleted = FALSE " +
                     "ORDER BY COALESCE(f.updated_at, f.created_at) DESC LIMIT ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, ownerId);
            stmt.setInt(2, limit > 0 ? limit : 10);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapFile(rs));
                }
            }
        }
        return list;
    }

    public java.util.Map<FileCategory, Long> getStorageBreakdownByUser(int ownerId) throws SQLException {
        java.util.Map<FileCategory, Long> map = new java.util.LinkedHashMap<>();
        for (FileCategory cat : FileCategory.values()) {
            map.put(cat, 0L);
        }
        String sql = "SELECT file_category, SUM(file_size) as total_bytes FROM files " +
                     "WHERE owner_id = ? AND is_deleted = FALSE GROUP BY file_category";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, ownerId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    try {
                        FileCategory cat = FileCategory.valueOf(rs.getString("file_category"));
                        map.put(cat, rs.getLong("total_bytes"));
                    } catch (Exception ignored) {}
                }
            }
        }
        return map;
    }

    private FileRecord mapFile(ResultSet rs) throws SQLException {
        FileRecord f = new FileRecord();
        f.setId(rs.getInt("id"));
        f.setFilename(rs.getString("filename"));
        f.setStoragePath(rs.getString("storage_path"));
        f.setFileType(rs.getString("file_type"));
        f.setFileCategory(FileCategory.valueOf(rs.getString("file_category")));
        f.setFileSize(rs.getLong("file_size"));
        int folder = rs.getInt("folder_id");
        f.setFolderId(rs.wasNull() ? null : folder);
        f.setFolderName(rs.getString("folder_name"));
        f.setOwnerId(rs.getInt("owner_id"));
        f.setOwnerName(rs.getString("owner_name"));
        f.setDeleted(rs.getBoolean("is_deleted"));
        f.setChecksum(rs.getString("checksum"));
        f.setCreatedAt(rs.getTimestamp("created_at"));
        f.setUpdatedAt(rs.getTimestamp("updated_at"));
        return f;
    }
}
