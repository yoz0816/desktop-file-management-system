package com.filemanagement.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Centralized JDBC Database Connection manager for MySQL 8.0.
 * Ensures consistent, safe connections across the application without code duplication.
 */
public class DatabaseConnection {

    private static Connection connection = null;

    // Private constructor to prevent direct instantiation
    private DatabaseConnection() {}

    static {
        try {
            Class.forName(DatabaseConfig.getDriver());
        } catch (ClassNotFoundException e) {
            System.err.println("MySQL JDBC Driver not found: " + e.getMessage());
        }
    }

    /**
     * Gets or establishes a shared JDBC Connection to MySQL.
     * Reopens connection if closed or invalid.
     *
     * @return active java.sql.Connection
     * @throws SQLException if a database access error occurs
     */
    public static synchronized Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed() || !connection.isValid(2)) {
            try {
                connection = DriverManager.getConnection(
                        DatabaseConfig.getUrl(),
                        DatabaseConfig.getUser(),
                        DatabaseConfig.getPassword()
                );
            } catch (SQLException e) {
                // If database doesn't exist yet, attempt auto-creation on the server
                if (e.getErrorCode() == 1049) { // 1049: Unknown database
                    createDatabaseIfNotExists();
                    connection = DriverManager.getConnection(
                            DatabaseConfig.getUrl(),
                            DatabaseConfig.getUser(),
                            DatabaseConfig.getPassword()
                    );
                } else {
                    throw e;
                }
            }
        }
        return connection;
    }

    /**
     * Automatically creates the database if it doesn't already exist.
     */
    private static void createDatabaseIfNotExists() {
        String serverUrl = "jdbc:mysql://localhost:3306/?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
        try (Connection serverConn = DriverManager.getConnection(
                serverUrl,
                DatabaseConfig.getUser(),
                DatabaseConfig.getPassword());
             PreparedStatement stmt = serverConn.prepareStatement(
                     "CREATE DATABASE IF NOT EXISTS file_management_system CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci")) {
            stmt.executeUpdate();
            System.out.println("Database 'file_management_system' created successfully.");
        } catch (SQLException ex) {
            System.err.println("Could not auto-create database: " + ex.getMessage());
        }
    }

    /**
     * Tests the database connection by executing a lightweight query.
     *
     * @return true if connection is valid and responsive, false otherwise.
     */
    public static boolean testConnection() {
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement("SELECT 1");
             ResultSet rs = stmt.executeQuery()) {
            return rs.next();
        } catch (SQLException e) {
            System.err.println("Database connection test failed: " + e.getMessage());
            return false;
        }
    }

    /**
     * Retrieves database product name and version.
     *
     * @return Version string or error message
     */
    public static String getDatabaseServerVersion() {
        try (Connection conn = getConnection()) {
            return conn.getMetaData().getDatabaseProductName() + " " + conn.getMetaData().getDatabaseProductVersion();
        } catch (SQLException e) {
            return "Unknown: " + e.getMessage();
        }
    }

    /**
     * Safely closes the database connection and shuts down MySQL cleanup threads.
     */
    public static synchronized void closeConnection() {
        if (connection != null) {
            try {
                if (!connection.isClosed()) {
                    connection.close();
                }
            } catch (SQLException e) {
                System.err.println("Error closing database connection: " + e.getMessage());
            } finally {
                connection = null;
            }
        }
        try {
            com.mysql.cj.jdbc.AbandonedConnectionCleanupThread.checkedShutdown();
        } catch (Exception ignored) {
        }
    }
}
