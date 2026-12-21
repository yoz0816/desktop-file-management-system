package com.filemanagement.database;

import java.sql.Connection;
import java.sql.Statement;

public class Phase8MigrationRunner {
    public static void main(String[] args) {
        System.out.println("Running Phase 8 Database Migration (file_versions table)...");
        String sql = "CREATE TABLE IF NOT EXISTS file_versions (" +
                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                "file_id INT NOT NULL, " +
                "version_number INT NOT NULL, " +
                "storage_path VARCHAR(500) NOT NULL, " +
                "file_size BIGINT NOT NULL, " +
                "checksum VARCHAR(64) NULL, " +
                "change_summary VARCHAR(255) NULL, " +
                "created_by INT NOT NULL, " +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                "CONSTRAINT fk_version_file FOREIGN KEY (file_id) REFERENCES files(id) ON DELETE CASCADE ON UPDATE CASCADE, " +
                "CONSTRAINT fk_version_user FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE CASCADE ON UPDATE CASCADE, " +
                "CONSTRAINT uq_file_version UNIQUE (file_id, version_number)" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;";

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
            System.out.println("[SUCCESS] Created table 'file_versions' in MySQL 8.0!");
        } catch (Exception e) {
            System.err.println("[ERROR] Migration failed: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
}
