package com.filemanagement.dao;

import com.filemanagement.database.DatabaseConnection;
import com.filemanagement.model.LoginHistory;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for user login history audit records.
 * Manages the `login_history` table in MySQL.
 */
public class LoginHistoryDao {

    public LoginHistoryDao() {
        ensureTableExists();
    }

    /**
     * Ensures the login_history table exists in MySQL.
     */
    public void ensureTableExists() {
        String sql = "CREATE TABLE IF NOT EXISTS login_history (" +
                "  login_id INT NOT NULL AUTO_INCREMENT PRIMARY KEY," +
                "  user_id INT NULL," +
                "  login_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP," +
                "  logout_time DATETIME NULL," +
                "  login_status VARCHAR(20) NOT NULL," +
                "  ip_address VARCHAR(45) NULL," +
                "  failure_reason VARCHAR(255) NULL," +
                "  CONSTRAINT fk_lh_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL," +
                "  INDEX idx_lh_user (user_id)," +
                "  INDEX idx_lh_time (login_time DESC)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci";

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        } catch (SQLException e) {
            System.err.println("Note: could not auto-create login_history table: " + e.getMessage());
        }
    }

    /**
     * Records a login attempt. Returns generated login_id.
     */
    public int recordLogin(Integer userId, String status, String ipAddress, String failureReason) {
        String sql = "INSERT INTO login_history (user_id, login_time, login_status, ip_address, failure_reason) " +
                     "VALUES (?, CURRENT_TIMESTAMP, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            if (userId != null && userId > 0) {
                stmt.setInt(1, userId);
            } else {
                stmt.setNull(1, Types.INTEGER);
            }
            stmt.setString(2, status != null ? status : "SUCCESS");
            stmt.setString(3, ipAddress != null ? ipAddress : "127.0.0.1");
            stmt.setString(4, failureReason);
            stmt.executeUpdate();

            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (SQLException e) {
            System.err.println("Could not record login history: " + e.getMessage());
        }
        return -1;
    }

    /**
     * Records logout time for a specific login_id session.
     */
    public boolean recordLogout(int loginId) {
        if (loginId <= 0) return false;
        String sql = "UPDATE login_history SET logout_time = CURRENT_TIMESTAMP WHERE login_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, loginId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Could not record logout time: " + e.getMessage());
            return false;
        }
    }

    /**
     * Retrieves recent login history for a specific user.
     */
    public List<LoginHistory> findByUser(int userId, int limit) throws SQLException {
        List<LoginHistory> list = new ArrayList<>();
        String sql = "SELECT * FROM login_history WHERE user_id = ? ORDER BY login_time DESC LIMIT ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, limit > 0 ? limit : 20);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapResultSet(rs));
                }
            }
        }
        return list;
    }

    /**
     * Retrieves all recent login events (Admin view).
     */
    public List<LoginHistory> findRecent(int limit) throws SQLException {
        List<LoginHistory> list = new ArrayList<>();
        String sql = "SELECT lh.*, u.username FROM login_history lh " +
                     "LEFT JOIN users u ON lh.user_id = u.id " +
                     "ORDER BY lh.login_time DESC LIMIT ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, limit > 0 ? limit : 50);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    LoginHistory record = mapResultSet(rs);
                    record.setUsername(rs.getString("username"));
                    list.add(record);
                }
            }
        }
        return list;
    }

    private LoginHistory mapResultSet(ResultSet rs) throws SQLException {
        int userIdVal = rs.getInt("user_id");
        Integer userId = rs.wasNull() ? null : userIdVal;
        return new LoginHistory(
            rs.getInt("login_id"),
            userId,
            rs.getTimestamp("login_time"),
            rs.getTimestamp("logout_time"),
            rs.getString("login_status"),
            rs.getString("ip_address"),
            rs.getString("failure_reason")
        );
    }
}
