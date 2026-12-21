package com.filemanagement.dao;

import com.filemanagement.database.DatabaseConnection;
import com.filemanagement.model.FilePermission;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class PermissionDao {

    public List<FilePermission> findByFileId(int fileId) throws SQLException {
        List<FilePermission> list = new ArrayList<>();
        String sql = "SELECT p.*, u.username, u.full_name as user_full_name, f.filename " +
                     "FROM file_permissions p " +
                     "JOIN users u ON p.user_id = u.id " +
                     "JOIN files f ON p.file_id = f.id " +
                     "WHERE p.file_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, fileId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapPermission(rs));
                }
            }
        }
        return list;
    }

    public FilePermission findByFileAndUser(int fileId, int userId) throws SQLException {
        String sql = "SELECT p.*, u.username, u.full_name as user_full_name, f.filename " +
                     "FROM file_permissions p " +
                     "JOIN users u ON p.user_id = u.id " +
                     "JOIN files f ON p.file_id = f.id " +
                     "WHERE p.file_id = ? AND p.user_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, fileId);
            stmt.setInt(2, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapPermission(rs);
                }
            }
        }
        return null;
    }

    public boolean saveOrUpdate(FilePermission p) throws SQLException {
        String sql = "INSERT INTO file_permissions (file_id, user_id, can_view, can_download, can_edit, can_delete, can_share, granted_by) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?) " +
                     "ON DUPLICATE KEY UPDATE can_view=VALUES(can_view), can_download=VALUES(can_download), " +
                     "can_edit=VALUES(can_edit), can_delete=VALUES(can_delete), can_share=VALUES(can_share), granted_by=VALUES(granted_by)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, p.getFileId());
            stmt.setInt(2, p.getUserId());
            stmt.setBoolean(3, p.isCanView());
            stmt.setBoolean(4, p.isCanDownload());
            stmt.setBoolean(5, p.isCanEdit());
            stmt.setBoolean(6, p.isCanDelete());
            stmt.setBoolean(7, p.isCanShare());
            stmt.setInt(8, p.getGrantedBy());
            return stmt.executeUpdate() > 0;
        }
    }

    public boolean revoke(int fileId, int userId) throws SQLException {
        String sql = "DELETE FROM file_permissions WHERE file_id = ? AND user_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, fileId);
            stmt.setInt(2, userId);
            return stmt.executeUpdate() > 0;
        }
    }

    private FilePermission mapPermission(ResultSet rs) throws SQLException {
        FilePermission p = new FilePermission();
        p.setId(rs.getInt("id"));
        p.setFileId(rs.getInt("file_id"));
        p.setFilename(rs.getString("filename"));
        p.setUserId(rs.getInt("user_id"));
        p.setUsername(rs.getString("username"));
        p.setUserFullName(rs.getString("user_full_name"));
        p.setCanView(rs.getBoolean("can_view"));
        p.setCanDownload(rs.getBoolean("can_download"));
        p.setCanEdit(rs.getBoolean("can_edit"));
        p.setCanDelete(rs.getBoolean("can_delete"));
        p.setCanShare(rs.getBoolean("can_share"));
        p.setGrantedBy(rs.getInt("granted_by"));
        p.setCreatedAt(rs.getTimestamp("created_at"));
        p.setUpdatedAt(rs.getTimestamp("updated_at"));
        return p;
    }
}
