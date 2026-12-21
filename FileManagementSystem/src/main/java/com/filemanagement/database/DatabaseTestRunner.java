package com.filemanagement.database;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

/**
 * CLI Test Runner to verify MySQL JDBC connectivity.
 */
public class DatabaseTestRunner {

    public static void main(String[] args) {
        System.out.println("==================================================");
        System.out.println("Testing MySQL 8.0 JDBC Connection...");
        System.out.println("URL: " + DatabaseConfig.getUrl());
        System.out.println("User: " + DatabaseConfig.getUser());
        System.out.println("==================================================");

        try (Connection conn = DatabaseConnection.getConnection()) {
            if (conn != null && !conn.isClosed()) {
                DatabaseMetaData meta = conn.getMetaData();
                System.out.println("[SUCCESS] Connected to database: " + conn.getCatalog());
                System.out.println("[SUCCESS] Database Product: " + meta.getDatabaseProductName());
                System.out.println("[SUCCESS] Database Version: " + meta.getDatabaseProductVersion());
                System.out.println("[SUCCESS] Driver Name:      " + meta.getDriverName());
                System.out.println("[SUCCESS] Driver Version:   " + meta.getDriverVersion());

                // Execute test PreparedStatement
                try (PreparedStatement stmt = conn.prepareStatement("SELECT DATABASE(), CURRENT_TIMESTAMP(), VERSION()")) {
                    try (ResultSet rs = stmt.executeQuery()) {
                        if (rs.next()) {
                            System.out.println("[SUCCESS] Active DB:      " + rs.getString(1));
                            System.out.println("[SUCCESS] Server Time:    " + rs.getString(2));
                            System.out.println("[SUCCESS] MySQL Version:  " + rs.getString(3));
                        }
                    }
                }
                System.out.println("==================================================");
                System.out.println("MySQL JDBC Connection Verification PASSED!");
                System.out.println("==================================================");
            } else {
                System.err.println("[FAILURE] Connection is null or closed.");
                System.exit(1);
            }
        } catch (Exception e) {
            System.err.println("[FAILURE] Connection failed with exception: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        } finally {
            DatabaseConnection.closeConnection();
        }
    }
}
