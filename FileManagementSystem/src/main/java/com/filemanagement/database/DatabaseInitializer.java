package com.filemanagement.database;

import com.filemanagement.util.PasswordUtil;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Automates schema creation, table initialization, and sample data population
 * using standard JDBC Statements and PreparedStatements.
 */
public class DatabaseInitializer {

    /**
     * Executes SQL script file statement by statement.
     *
     * @param scriptPath Path to the SQL file on disk
     * @throws Exception if an error occurs reading or executing the script
     */
    public static void executeSqlScript(String scriptPath) throws Exception {
        Path path = Paths.get(scriptPath);
        if (!Files.exists(path)) {
            throw new IllegalArgumentException("Script file not found: " + scriptPath);
        }

        List<String> statements = parseSqlStatements(Files.newInputStream(path));
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (Statement stmt = conn.createStatement()) {
                for (String sql : statements) {
                    String cleanSql = sql.trim();
                    if (!cleanSql.isEmpty()) {
                        stmt.execute(cleanSql);
                    }
                }
            }
            conn.commit();
            conn.setAutoCommit(true);
            System.out.println("[SUCCESS] Executed script: " + scriptPath);
        }
    }

    /**
     * Splits SQL script by semicolon while ignoring comments and blank lines.
     */
    private static List<String> parseSqlStatements(InputStream inputStream) throws Exception {
        List<String> statements = new ArrayList<>();
        StringBuilder currentStmt = new StringBuilder();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                // Skip full-line comments and empty lines
                if (trimmed.startsWith("--") || trimmed.startsWith("/*") || trimmed.isEmpty()) {
                    continue;
                }
                // Strip inline comments if any
                int commentIndex = line.indexOf("-- ");
                if (commentIndex >= 0) {
                    line = line.substring(0, commentIndex).trim();
                }

                currentStmt.append(" ").append(line);
                if (line.endsWith(";")) {
                    String s = currentStmt.toString().trim();
                    if (s.endsWith(";")) {
                        s = s.substring(0, s.length() - 1).trim();
                    }
                    if (!s.isEmpty()) {
                        statements.add(s);
                    }
                    currentStmt.setLength(0);
                }
            }
        }
        String remaining = currentStmt.toString().trim();
        if (remaining.endsWith(";")) {
            remaining = remaining.substring(0, remaining.length() - 1).trim();
        }
        if (!remaining.isEmpty()) {
            statements.add(remaining);
        }
        return statements;
    }

    /**
     * Ensures default Administrator account exists safely on first run.
     */
    public static void ensureDefaultRolesAndAdmin() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            // 1. Ensure Roles exist
            ensureRole(conn, "ADMINISTRATOR", "System Administrator with full access");
            ensureRole(conn, "MANAGER", "Department Manager with file management and sharing permissions");
            ensureRole(conn, "USER", "Standard user with file upload, download, and personal storage access");

            // 2. Ensure Admin account exists
            int adminRoleId = getRoleIdByName(conn, "ADMINISTRATOR");
            if (adminRoleId > 0) {
                String checkAdminSql = "SELECT id FROM users WHERE username = ? OR role_id = ?";
                try (PreparedStatement checkStmt = conn.prepareStatement(checkAdminSql)) {
                    checkStmt.setString(1, "admin");
                    checkStmt.setInt(2, adminRoleId);
                    try (ResultSet rs = checkStmt.executeQuery()) {
                        if (!rs.next()) {
                            // Create Default Administrator
                            String hashedPass = PasswordUtil.hashPassword("Admin@123");
                            String insertAdminSql = "INSERT INTO users (username, email, password_hash, full_name, role_id, status) " +
                                    "VALUES (?, ?, ?, ?, ?, 'ACTIVE')";
                            try (PreparedStatement insertStmt = conn.prepareStatement(insertAdminSql)) {
                                insertStmt.setString(1, "admin");
                                insertStmt.setString(2, "admin@filemanagement.com");
                                insertStmt.setString(3, hashedPass);
                                insertStmt.setString(4, "System Administrator");
                                insertStmt.setInt(5, adminRoleId);
                                insertStmt.executeUpdate();
                                System.out.println("[INITIALIZATION] Created safe default Administrator: 'admin' (password: Admin@123)");
                            }
                        }
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("Error initializing roles/admin: " + e.getMessage());
        }
    }

    private static void ensureRole(Connection conn, String roleName, String description) throws SQLException {
        String checkSql = "SELECT id FROM roles WHERE name = ?";
        try (PreparedStatement stmt = conn.prepareStatement(checkSql)) {
            stmt.setString(1, roleName);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    String insertSql = "INSERT INTO roles (name, description) VALUES (?, ?)";
                    try (PreparedStatement insertStmt = conn.prepareStatement(insertSql)) {
                        insertStmt.setString(1, roleName);
                        insertStmt.setString(2, description);
                        insertStmt.executeUpdate();
                    }
                }
            }
        }
    }

    private static int getRoleIdByName(Connection conn, String roleName) throws SQLException {
        String sql = "SELECT id FROM roles WHERE name = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, roleName);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("id");
                }
            }
        }
        return -1;
    }

    public static void main(String[] args) {
        System.out.println("==================================================");
        System.out.println("Running Phase 3 Database Initializer...");
        System.out.println("==================================================");

        try {
            // 1. Run schema.sql
            executeSqlScript("database/schema.sql");

            // 2. Run sample_data.sql
            executeSqlScript("database/sample_data.sql");

            // 3. Ensure safe default admin
            ensureDefaultRolesAndAdmin();

            System.out.println("==================================================");
            System.out.println("Phase 3 Database Schema & Sample Data Initialized!");
            System.out.println("==================================================");
        } catch (Exception e) {
            System.err.println("Database initialization failed: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        } finally {
            DatabaseConnection.closeConnection();
        }
    }
}
