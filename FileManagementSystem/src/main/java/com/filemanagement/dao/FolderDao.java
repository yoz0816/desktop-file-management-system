package com.filemanagement.dao;

import com.filemanagement.database.DatabaseConnection;
import com.filemanagement.model.Folder;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class FolderDao {

    public Folder findById(int id) throws SQLException {
        String sql = "SELECT f.*, u.full_name as owner_name FROM folders f " +
                     "JOIN users u ON f.owner_id = u.id WHERE f.id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapFolder(rs);
                }
            }
        }
        return null;
    }

    public List<Folder> findByOwnerAndParent(int ownerId, Integer parentId) throws SQLException {
        if (com.filemanagement.api.ApiClient.getInstance().isAuthenticated()) {
            try {
                return new com.filemanagement.api.FolderApiService().listFolders(parentId);
            } catch (Exception e) {
                System.err.println("[FolderDao] REST API listFolders error: " + e.getMessage());
            }
        }
        List<Folder> list = new ArrayList<>();
        String sql = parentId == null 
            ? "SELECT f.*, u.full_name as owner_name FROM folders f JOIN users u ON f.owner_id = u.id WHERE f.owner_id = ? AND f.parent_id IS NULL AND f.is_deleted = FALSE ORDER BY f.name ASC"
            : "SELECT f.*, u.full_name as owner_name FROM folders f JOIN users u ON f.owner_id = u.id WHERE f.owner_id = ? AND f.parent_id = ? AND f.is_deleted = FALSE ORDER BY f.name ASC";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, ownerId);
            if (parentId != null) {
                stmt.setInt(2, parentId);
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapFolder(rs));
                }
            }
        }
        return list;
    }

    public List<Folder> findAllByOwner(int ownerId) throws SQLException {
        if (com.filemanagement.api.ApiClient.getInstance().isAuthenticated()) {
            try {
                return new com.filemanagement.api.FolderApiService().listFolders(null);
            } catch (Exception e) {
                System.err.println("[FolderDao] REST API findAllByOwner error: " + e.getMessage());
            }
        }
        List<Folder> list = new ArrayList<>();
        String sql = "SELECT f.*, u.full_name as owner_name FROM folders f " +
                     "JOIN users u ON f.owner_id = u.id WHERE f.owner_id = ? AND f.is_deleted = FALSE ORDER BY f.path ASC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, ownerId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapFolder(rs));
                }
            }
        }
        return list;
    }

    public boolean createFolder(Folder folder) throws SQLException {
        String sql = "INSERT INTO folders (name, parent_id, owner_id, path, is_deleted) VALUES (?, ?, ?, ?, FALSE)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, folder.getName());
            if (folder.getParentId() != null) {
                stmt.setInt(2, folder.getParentId());
            } else {
                stmt.setNull(2, Types.INTEGER);
            }
            stmt.setInt(3, folder.getOwnerId());
            stmt.setString(4, folder.getPath());
            int affected = stmt.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = stmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        folder.setId(rs.getInt(1));
                    }
                }
                return true;
            }
        }
        return false;
    }

    public boolean renameFolder(int id, String newName, String newPath) throws SQLException {
        String sql = "UPDATE folders SET name = ?, path = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, newName);
            stmt.setString(2, newPath);
            stmt.setInt(3, id);
            return stmt.executeUpdate() > 0;
        }
    }

    public boolean softDeleteFolder(int id) throws SQLException {
        String sql = "UPDATE folders SET is_deleted = TRUE WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            return stmt.executeUpdate() > 0;
        }
    }

    public boolean restoreFolder(int id) throws SQLException {
        String sql = "UPDATE folders SET is_deleted = FALSE WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            return stmt.executeUpdate() > 0;
        }
    }

    public boolean deletePermanent(int id) throws SQLException {
        String sql = "DELETE FROM folders WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            return stmt.executeUpdate() > 0;
        }
    }

    public int countByUser(int ownerId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM folders WHERE owner_id = ? AND is_deleted = FALSE";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, ownerId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        return 0;
    }

    private Folder mapFolder(ResultSet rs) throws SQLException {
        Folder f = new Folder();
        f.setId(rs.getInt("id"));
        f.setName(rs.getString("name"));
        int parent = rs.getInt("parent_id");
        f.setParentId(rs.wasNull() ? null : parent);
        f.setOwnerId(rs.getInt("owner_id"));
        f.setOwnerName(rs.getString("owner_name"));
        f.setPath(rs.getString("path"));
        f.setDeleted(rs.getBoolean("is_deleted"));
        f.setCreatedAt(rs.getTimestamp("created_at"));
        f.setUpdatedAt(rs.getTimestamp("updated_at"));
        return f;
    }
}
