-- ===================================================================
-- Secure Multi-User Desktop File Management System
-- Database Backup Archive for MySQL 8.0
-- Database: file_management_system
-- Backup Date: 2026-10-22
-- ===================================================================

CREATE DATABASE IF NOT EXISTS file_management_system
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE file_management_system;

SET FOREIGN_KEY_CHECKS = 0;

-- Roles table backup
DROP TABLE IF EXISTS roles;
CREATE TABLE roles (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE,
    description VARCHAR(255) NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO roles (id, name, description) VALUES
(1, 'ADMINISTRATOR', 'Full system access, user management, backups, and security settings'),
(2, 'MANAGER', 'Departmental management, file sharing, folder controls, and audit view'),
(3, 'USER', 'Standard user with personal file storage, upload, download, and sharing permissions');

-- Users table backup
DROP TABLE IF EXISTS users;
CREATE TABLE users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    role_id INT NOT NULL,
    status ENUM('ACTIVE', 'INACTIVE', 'SUSPENDED') DEFAULT 'ACTIVE',
    storage_quota BIGINT DEFAULT 1073741824,
    used_storage BIGINT DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    last_login TIMESTAMP NULL,
    CONSTRAINT fk_backup_users_role FOREIGN KEY (role_id) REFERENCES roles(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO users (id, username, email, password_hash, full_name, role_id, status, storage_quota, used_storage) VALUES
(1, 'admin', 'admin@filemanagement.com', '$2a$12$EnQTE5fQ.gpLIFKCAhULHuKsVBQ6a/wodvpLH55zc.wGjhImdGee2', 'System Administrator', 1, 'ACTIVE', 10737418240, 15485760),
(2, 'manager', 'manager@filemanagement.com', '$2a$12$fXPAQYFDIYBDbuZLF6ssJOSR3lyaWUnd8EsOFvlh/1ZYfjq7lgBTC', 'Operations Manager', 2, 'ACTIVE', 5368709120, 8388608),
(3, 'john_doe', 'john@filemanagement.com', '$2a$12$3z6N.m4NZpbT6AIVMnwVFejk5RqEUTzv7OWrqJVsh6m5Fvnm70Vli', 'John Doe', 3, 'ACTIVE', 2147483648, 4194304);

SET FOREIGN_KEY_CHECKS = 1;
