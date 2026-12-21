package com.filemanagement.dao;

import com.filemanagement.database.DatabaseConnection;
import com.filemanagement.model.FileVersion;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class FileVersionDao {

    public List<FileVersion> findByFileId(int fileId) throws SQLException {
        List<FileVersion> list = new ArrayList<>();
        String sql = "SELECT fv.*, u.full_name as created_by_name FROM file_versions fv " +
                     "JOIN users u ON fv.created_by = u.id " +
                     "WHERE fv.file_id = ? ORDER BY fv.version_number DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, fileId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapVersion(rs));
                }
            }
        }
        return list;
    }

    public int getLatestVersionNumber(int fileId) throws SQLException {
        String sql = "SELECT COALESCE(MAX(version_number), 0) FROM file_versions WHERE file_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, fileId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return 0;
    }

    public FileVersion findById(int id) throws SQLException {
        String sql = "SELECT fv.*, u.full_name as created_by_name FROM file_versions fv " +
                     "JOIN users u ON fv.created_by = u.id WHERE fv.id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapVersion(rs);
                }
            }
        }
        return null;
    }

    public boolean createVersion(FileVersion version) throws SQLException {
        String sql = "INSERT INTO file_versions (file_id, version_number, storage_path, file_size, checksum, change_summary, created_by) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, version.getFileId());
            stmt.setInt(2, version.getVersionNumber());
            stmt.setString(3, version.getStoragePath());
            stmt.setLong(4, version.getFileSize());
            stmt.setString(5, version.getChecksum());
            stmt.setString(6, version.getChangeSummary());
            stmt.setInt(7, version.getCreatedBy());
            int affected = stmt.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = stmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        version.setId(rs.getInt(1));
                    }
                }
                return true;
            }
        }
        return false;
    }

    private FileVersion mapVersion(ResultSet rs) throws SQLException {
        FileVersion v = new FileVersion();
        v.setId(rs.getInt("id"));
        v.setFileId(rs.getInt("file_id"));
        v.setVersionNumber(rs.getInt("version_number"));
        v.setStoragePath(rs.getString("storage_path"));
        v.setFileSize(rs.getLong("file_size"));
        v.setChecksum(rs.getString("checksum"));
        v.setChangeSummary(rs.getString("change_summary"));
        v.setCreatedBy(rs.getInt("created_by"));
        v.setCreatedByName(rs.getString("created_by_name"));
        v.setCreatedAt(rs.getTimestamp("created_at"));
        return v;
    }
}
