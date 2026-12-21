package com.filemanagement.dao;

import com.filemanagement.database.DatabaseConnection;
import com.filemanagement.model.BackupRecord;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class BackupDao {

    public List<BackupRecord> findAll() throws SQLException {
        List<BackupRecord> list = new ArrayList<>();
        String sql = "SELECT b.*, u.full_name as created_by_name FROM backups b " +
                     "JOIN users u ON b.created_by = u.id ORDER BY b.created_at DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(mapBackup(rs));
            }
        }
        return list;
    }

    public boolean createBackupRecord(BackupRecord record) throws SQLException {
        String sql = "INSERT INTO backups (backup_name, backup_path, backup_type, backup_size, status, created_by) " +
                     "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, record.getBackupName());
            stmt.setString(2, record.getBackupPath());
            stmt.setString(3, record.getBackupType());
            stmt.setLong(4, record.getBackupSize());
            stmt.setString(5, record.getStatus());
            stmt.setInt(6, record.getCreatedBy());
            int affected = stmt.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = stmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        record.setId(rs.getInt(1));
                    }
                }
                return true;
            }
        }
        return false;
    }

    private BackupRecord mapBackup(ResultSet rs) throws SQLException {
        BackupRecord b = new BackupRecord();
        b.setId(rs.getInt("id"));
        b.setBackupName(rs.getString("backup_name"));
        b.setBackupPath(rs.getString("backup_path"));
        b.setBackupType(rs.getString("backup_type"));
        b.setBackupSize(rs.getLong("backup_size"));
        b.setStatus(rs.getString("status"));
        b.setCreatedBy(rs.getInt("created_by"));
        b.setCreatedByName(rs.getString("created_by_name"));
        b.setCreatedAt(rs.getTimestamp("created_at"));
        return b;
    }
}
