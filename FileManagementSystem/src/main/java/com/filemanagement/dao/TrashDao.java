package com.filemanagement.dao;

import com.filemanagement.database.DatabaseConnection;
import com.filemanagement.model.TrashItem;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class TrashDao {

    public List<TrashItem> findByDeletedBy(int userId) throws SQLException {
        List<TrashItem> list = new ArrayList<>();
        String sql = "SELECT t.*, u.full_name as deleted_by_name FROM trash t " +
                     "JOIN users u ON t.deleted_by = u.id " +
                     "WHERE t.deleted_by = ? ORDER BY t.deleted_at DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapTrash(rs));
                }
            }
        }
        return list;
    }

    public List<TrashItem> findAll() throws SQLException {
        List<TrashItem> list = new ArrayList<>();
        String sql = "SELECT t.*, u.full_name as deleted_by_name FROM trash t " +
                     "JOIN users u ON t.deleted_by = u.id ORDER BY t.deleted_at DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(mapTrash(rs));
            }
        }
        return list;
    }

    public boolean addToTrash(TrashItem item) throws SQLException {
        String sql = "INSERT INTO trash (item_type, item_id, original_name, original_path, deleted_by) " +
                     "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, item.getItemType());
            stmt.setInt(2, item.getItemId());
            stmt.setString(3, item.getOriginalName());
            stmt.setString(4, item.getOriginalPath());
            stmt.setInt(5, item.getDeletedBy());
            return stmt.executeUpdate() > 0;
        }
    }

    public boolean removeFromTrash(int id) throws SQLException {
        String sql = "DELETE FROM trash WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            return stmt.executeUpdate() > 0;
        }
    }

    public TrashItem findById(int id) throws SQLException {
        String sql = "SELECT t.*, u.full_name as deleted_by_name FROM trash t " +
                     "JOIN users u ON t.deleted_by = u.id WHERE t.id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapTrash(rs);
                }
            }
        }
        return null;
    }

    private TrashItem mapTrash(ResultSet rs) throws SQLException {
        TrashItem t = new TrashItem();
        t.setId(rs.getInt("id"));
        t.setItemType(rs.getString("item_type"));
        t.setItemId(rs.getInt("item_id"));
        t.setOriginalName(rs.getString("original_name"));
        t.setOriginalPath(rs.getString("original_path"));
        t.setDeletedBy(rs.getInt("deleted_by"));
        t.setDeletedByName(rs.getString("deleted_by_name"));
        t.setDeletedAt(rs.getTimestamp("deleted_at"));
        return t;
    }
}
