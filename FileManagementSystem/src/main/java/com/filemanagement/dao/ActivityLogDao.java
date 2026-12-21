package com.filemanagement.dao;

import com.filemanagement.database.DatabaseConnection;
import com.filemanagement.model.ActivityLog;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class ActivityLogDao {

    public void log(ActivityLog log) {
        String sql = "INSERT INTO activity_log (user_id, action, target_type, target_id, target_name, details, ip_address) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            if (log.getUserId() != null) {
                stmt.setInt(1, log.getUserId());
            } else {
                stmt.setNull(1, Types.INTEGER);
            }
            stmt.setString(2, log.getAction());
            stmt.setString(3, log.getTargetType());
            if (log.getTargetId() != null) {
                stmt.setInt(4, log.getTargetId());
            } else {
                stmt.setNull(4, Types.INTEGER);
            }
            stmt.setString(5, log.getTargetName());
            stmt.setString(6, log.getDetails());
            stmt.setString(7, log.getIpAddress() != null ? log.getIpAddress() : "127.0.0.1");
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Failed to write activity log: " + e.getMessage());
        }
    }

    public List<ActivityLog> findRecent(int limit) throws SQLException {
        if (com.filemanagement.api.ApiClient.getInstance().isAuthenticated()) {
            try {
                return new com.filemanagement.api.ActivityLogApiService().getAllActivity();
            } catch (Exception e) {
                System.err.println("[ActivityLogDao] API fallback: " + e.getMessage());
            }
        }
        List<ActivityLog> list = new ArrayList<>();
        String sql = "SELECT a.*, u.username FROM activity_log a " +
                     "LEFT JOIN users u ON a.user_id = u.id " +
                     "ORDER BY a.timestamp DESC LIMIT ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, limit);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapLog(rs));
                }
            }
        }
        return list;
    }

    public List<ActivityLog> findByUser(int userId, int limit) throws SQLException {
        if (com.filemanagement.api.ApiClient.getInstance().isAuthenticated()) {
            try {
                return new com.filemanagement.api.ActivityLogApiService().getMyActivity();
            } catch (Exception e) {
                System.err.println("[ActivityLogDao] API fallback: " + e.getMessage());
            }
        }
        List<ActivityLog> list = new ArrayList<>();
        String sql = "SELECT a.*, u.username FROM activity_log a " +
                     "LEFT JOIN users u ON a.user_id = u.id " +
                     "WHERE a.user_id = ? " +
                     "ORDER BY a.timestamp DESC LIMIT ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, limit);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapLog(rs));
                }
            }
        }
        return list;
    }

    private ActivityLog mapLog(ResultSet rs) throws SQLException {
        ActivityLog l = new ActivityLog();
        l.setId(rs.getInt("id"));
        int uid = rs.getInt("user_id");
        l.setUserId(rs.wasNull() ? null : uid);
        l.setUsername(rs.getString("username"));
        l.setAction(rs.getString("action"));
        l.setTargetType(rs.getString("target_type"));
        int tid = rs.getInt("target_id");
        l.setTargetId(rs.wasNull() ? null : tid);
        l.setTargetName(rs.getString("target_name"));
        l.setDetails(rs.getString("details"));
        l.setIpAddress(rs.getString("ip_address"));
        l.setTimestamp(rs.getTimestamp("timestamp"));
        return l;
    }
}
