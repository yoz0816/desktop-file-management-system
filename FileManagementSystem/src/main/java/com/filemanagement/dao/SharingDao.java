package com.filemanagement.dao;

import com.filemanagement.database.DatabaseConnection;
import com.filemanagement.model.FileShare;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class SharingDao {

    public List<FileShare> findByFileId(int fileId) throws SQLException {
        List<FileShare> list = new ArrayList<>();
        String sql = "SELECT fs.*, f.filename, u1.username as shared_by_username, " +
                     "u2.username as shared_with_username, u2.full_name as shared_with_full_name " +
                     "FROM file_sharing fs " +
                     "JOIN files f ON fs.file_id = f.id " +
                     "JOIN users u1 ON fs.shared_by_user_id = u1.id " +
                     "JOIN users u2 ON fs.shared_with_user_id = u2.id " +
                     "WHERE fs.file_id = ? AND fs.status = 'ACTIVE'";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, fileId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapShare(rs));
                }
            }
        }
        return list;
    }

    public boolean shareFile(int fileId, int sharedByUserId, int sharedWithUserId) throws SQLException {
        String sql = "INSERT INTO file_sharing (file_id, shared_by_user_id, shared_with_user_id, status) " +
                     "VALUES (?, ?, ?, 'ACTIVE') " +
                     "ON DUPLICATE KEY UPDATE status = 'ACTIVE', shared_at = CURRENT_TIMESTAMP";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, fileId);
            stmt.setInt(2, sharedByUserId);
            stmt.setInt(3, sharedWithUserId);
            return stmt.executeUpdate() > 0;
        }
    }

    public boolean revokeShare(int fileId, int sharedWithUserId) throws SQLException {
        String sql = "UPDATE file_sharing SET status = 'REVOKED' WHERE file_id = ? AND shared_with_user_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, fileId);
            stmt.setInt(2, sharedWithUserId);
            return stmt.executeUpdate() > 0;
        }
    }

    private FileShare mapShare(ResultSet rs) throws SQLException {
        FileShare s = new FileShare();
        s.setId(rs.getInt("id"));
        s.setFileId(rs.getInt("file_id"));
        s.setFilename(rs.getString("filename"));
        s.setSharedByUserId(rs.getInt("shared_by_user_id"));
        s.setSharedByUsername(rs.getString("shared_by_username"));
        s.setSharedWithUserId(rs.getInt("shared_with_user_id"));
        s.setSharedWithUsername(rs.getString("shared_with_username"));
        s.setSharedWithFullName(rs.getString("shared_with_full_name"));
        s.setStatus(rs.getString("status"));
        s.setSharedAt(rs.getTimestamp("shared_at"));
        s.setExpiresAt(rs.getTimestamp("expires_at"));
        return s;
    }
}
