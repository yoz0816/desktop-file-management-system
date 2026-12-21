package com.filemanagement.server;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Spring Boot entry point for the Secure File Management Server.
 */
@SpringBootApplication
@EnableScheduling
public class ServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(ServerApplication.class, args);
    }

    /**
     * Ensures the users table supports soft deletion (DELETED status + deleted_at) and
     * self-registration identification verification (PENDING status + identification columns)
     * on pre-existing MySQL schemas without requiring manual database re-initialization.
     */
    @Bean
    CommandLineRunner ensureUserSoftDeleteSchema(JdbcTemplate jdbcTemplate) {
        return args -> {
            try {
                jdbcTemplate.execute(
                        "ALTER TABLE users MODIFY COLUMN status ENUM('ACTIVE', 'PENDING', 'INACTIVE', 'SUSPENDED', 'DELETED') DEFAULT 'ACTIVE'");
                String[][] requiredCols = {
                        {"deleted_at", "TIMESTAMP NULL"},
                        {"identification_number", "VARCHAR(100) NULL"},
                        {"identification_doc_url", "VARCHAR(500) NULL"}
                };
                for (String[] col : requiredCols) {
                    Integer colCount = jdbcTemplate.queryForObject(
                            "SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = ?",
                            Integer.class, col[0]);
                    if (colCount == null || colCount == 0) {
                        jdbcTemplate.execute("ALTER TABLE users ADD COLUMN " + col[0] + " " + col[1]);
                    }
                }
            } catch (Exception e) {
                System.err.println("[SchemaMigration] Note: " + e.getMessage());
            }
        };
    }
}
