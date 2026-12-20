-- ===================================================================
-- Secure Multi-User Desktop File Management System
-- Sample Data Script for MySQL 8.0
-- Database: file_management_system
-- ===================================================================

USE file_management_system;

SET FOREIGN_KEY_CHECKS = 0;

-- -------------------------------------------------------------------
-- 1. Insert Roles
-- -------------------------------------------------------------------
INSERT INTO roles (id, name, description) VALUES
(1, 'ADMINISTRATOR', 'Full system access, user management, backups, and security settings'),
(2, 'MANAGER', 'Departmental management, file sharing, folder controls, and audit view'),
(3, 'USER', 'Standard user with personal file storage, upload, download, and sharing permissions')
ON DUPLICATE KEY UPDATE name=VALUES(name), description=VALUES(description);

-- -------------------------------------------------------------------
-- 2. Insert Users (All passwords securely hashed using BCrypt)
-- Passwords:
-- admin: Admin@123
-- manager: Manager@123
-- john_doe: User@123
-- -------------------------------------------------------------------
INSERT INTO users (id, username, email, password_hash, full_name, role_id, status, storage_quota, used_storage) VALUES
(1, 'admin', 'admin@filemanagement.com', '$2a$12$EnQTE5fQ.gpLIFKCAhULHuKsVBQ6a/wodvpLH55zc.wGjhImdGee2', 'System Administrator', 1, 'ACTIVE', 10737418240, 15485760), -- 10GB Quota
(2, 'manager', 'manager@filemanagement.com', '$2a$12$fXPAQYFDIYBDbuZLF6ssJOSR3lyaWUnd8EsOFvlh/1ZYfjq7lgBTC', 'Operations Manager', 2, 'ACTIVE', 5368709120, 8388608),    -- 5GB Quota
(3, 'john_doe', 'john@filemanagement.com', '$2a$12$3z6N.m4NZpbT6AIVMnwVFejk5RqEUTzv7OWrqJVsh6m5Fvnm70Vli', 'John Doe', 3, 'ACTIVE', 2147483648, 4194304)             -- 2GB Quota
ON DUPLICATE KEY UPDATE full_name=VALUES(full_name), role_id=VALUES(role_id);

-- -------------------------------------------------------------------
-- 3. Insert Folders (including Nested folder hierarchy)
-- -------------------------------------------------------------------
INSERT INTO folders (id, name, parent_id, owner_id, path, is_deleted) VALUES
(1, 'Company Documents', NULL, 1, '/Company Documents', FALSE),
(2, 'Financial Reports', 1, 1, '/Company Documents/Financial Reports', FALSE),
(3, 'Project Assets', NULL, 2, '/Project Assets', FALSE),
(4, 'Marketing Images', 3, 2, '/Project Assets/Marketing Images', FALSE),
(5, 'My Personal Drive', NULL, 3, '/My Personal Drive', FALSE)
ON DUPLICATE KEY UPDATE name=VALUES(name), path=VALUES(path);

-- -------------------------------------------------------------------
-- 4. Insert Files
-- -------------------------------------------------------------------
INSERT INTO files (id, filename, storage_path, file_type, file_category, file_size, folder_id, owner_id, is_deleted, checksum) VALUES
(1, 'Corporate_Policy_2026.pdf', 'storage/pdf/Corporate_Policy_2026.pdf', 'application/pdf', 'PDF', 1450200, 1, 1, FALSE, 'e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855'),
(2, 'Q1_Financial_Summary.xlsx', 'storage/spreadsheets/Q1_Financial_Summary.xlsx', 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet', 'SPREADSHEETS', 342000, 2, 1, FALSE, '5e884898da28047151d0e56f8dc6292773603d0d6aabbdd62a11ef721d1542d8'),
(3, 'Brand_Banner_Hero.png', 'storage/images/Brand_Banner_Hero.png', 'image/png', 'IMAGES', 2560000, 4, 2, FALSE, '4b227777d4dd1fc61c6f884f48641d02b4d121d3fd328cb08b5531fcacdabf8a'),
(4, 'Product_Demo_Walkthrough.mp4', 'storage/videos/Product_Demo_Walkthrough.mp4', 'video/mp4', 'VIDEOS', 8500000, 3, 2, FALSE, 'ef2d127de37b942baad06145e54b0c619a1f22327b2ebbcfbec78f5564afe39d'),
(5, 'Project_Requirements.docx', 'storage/documents/Project_Requirements.docx', 'application/vnd.openxmlformats-officedocument.wordprocessingml.document', 'DOCUMENTS', 520000, 5, 3, FALSE, '8c6976e5b5410415bde908bd4dee15dfb167a9c873fc4bb8a81f6f2ab448a918'),
(6, 'System_Configuration.json', 'storage/other/System_Configuration.json', 'application/json', 'OTHER', 15400, 5, 3, FALSE, 'a665a45920422f9d417e4867efdc4fb8a04a1f3fff1fa07e998e86f7f7a27ae3')
ON DUPLICATE KEY UPDATE filename=VALUES(filename), file_size=VALUES(file_size);

-- -------------------------------------------------------------------
-- 5. Insert File Permissions
-- -------------------------------------------------------------------
INSERT INTO file_permissions (id, file_id, user_id, can_view, can_download, can_edit, can_delete, can_share, granted_by) VALUES
(1, 1, 2, TRUE, TRUE, FALSE, FALSE, TRUE, 1),  -- Manager can view, download, share Corporate Policy
(2, 1, 3, TRUE, TRUE, FALSE, FALSE, FALSE, 1), -- John Doe can view and download Corporate Policy
(3, 3, 3, TRUE, TRUE, TRUE, FALSE, FALSE, 2)   -- John Doe can view, download, edit Brand Banner
ON DUPLICATE KEY UPDATE can_view=VALUES(can_view), can_download=VALUES(can_download);

-- -------------------------------------------------------------------
-- 6. Insert File Sharing
-- -------------------------------------------------------------------
INSERT INTO file_sharing (id, file_id, shared_by_user_id, shared_with_user_id, status) VALUES
(1, 1, 1, 2, 'ACTIVE'),
(2, 1, 1, 3, 'ACTIVE'),
(3, 3, 2, 3, 'ACTIVE')
ON DUPLICATE KEY UPDATE status=VALUES(status);

-- -------------------------------------------------------------------
-- 7. Insert Activity Log
-- -------------------------------------------------------------------
INSERT INTO activity_log (id, user_id, action, target_type, target_id, target_name, details, ip_address) VALUES
(1, 1, 'LOGIN', 'SYSTEM', NULL, 'Authentication Service', 'Administrator logged into desktop system', '127.0.0.1'),
(2, 1, 'UPLOAD', 'FILE', 1, 'Corporate_Policy_2026.pdf', 'Uploaded new corporate policy document (1.45 MB)', '127.0.0.1'),
(3, 1, 'SHARE', 'FILE', 1, 'Corporate_Policy_2026.pdf', 'Shared corporate policy with manager and john_doe', '127.0.0.1'),
(4, 2, 'LOGIN', 'SYSTEM', NULL, 'Authentication Service', 'Manager logged in successfully', '127.0.0.1'),
(5, 2, 'UPLOAD', 'FILE', 3, 'Brand_Banner_Hero.png', 'Uploaded marketing banner image', '127.0.0.1'),
(6, 3, 'LOGIN', 'SYSTEM', NULL, 'Authentication Service', 'User John Doe logged in', '127.0.0.1'),
(7, 3, 'UPLOAD', 'FILE', 5, 'Project_Requirements.docx', 'Uploaded project requirements document', '127.0.0.1')
ON DUPLICATE KEY UPDATE target_name=VALUES(target_name);

-- -------------------------------------------------------------------
-- 8. Insert Sample Trash Item
-- -------------------------------------------------------------------
INSERT INTO trash (id, item_type, item_id, original_name, original_path, deleted_by) VALUES
(1, 'FILE', 6, 'Old_Draft_Notes.txt', '/My Personal Drive/Old_Draft_Notes.txt', 3)
ON DUPLICATE KEY UPDATE original_name=VALUES(original_name);

-- -------------------------------------------------------------------
-- 9. Insert Sample Backup Record
-- -------------------------------------------------------------------
INSERT INTO backups (id, backup_name, backup_path, backup_type, backup_size, status, created_by) VALUES
(1, 'System_Full_Backup_Initial.sql', 'database/backup.sql', 'DATABASE', 35840, 'COMPLETED', 1)
ON DUPLICATE KEY UPDATE backup_name=VALUES(backup_name);

-- -------------------------------------------------------------------
-- 10. Insert Notifications
-- -------------------------------------------------------------------
INSERT INTO notifications (id, user_id, title, message, type, is_read) VALUES
(1, 2, 'New File Shared With You', 'Administrator has shared "Corporate_Policy_2026.pdf" with you.', 'SHARE', FALSE),
(2, 3, 'New File Shared With You', 'Administrator has shared "Corporate_Policy_2026.pdf" with you.', 'SHARE', FALSE),
(3, 3, 'Permission Granted', 'Manager granted you Edit permission on "Brand_Banner_Hero.png".', 'PERMISSION', FALSE),
(4, 1, 'System Initialized', 'Database and security subsystems initialized successfully.', 'SYSTEM', TRUE)
ON DUPLICATE KEY UPDATE title=VALUES(title);

-- -------------------------------------------------------------------
-- 11. Insert Sample Tags & File Tag Associations
-- -------------------------------------------------------------------
INSERT INTO tags (tag_id, user_id, name, color) VALUES
(1, 1, 'Important', '#ef4444'),
(2, 1, 'Policy', '#3b82f6'),
(3, 1, 'Finance', '#10b981'),
(4, 2, 'Marketing', '#f59e0b'),
(5, 2, 'Design', '#8b5cf6'),
(6, 3, 'Work in Progress', '#06b6d4'),
(7, 3, 'Personal', '#ec4899')
ON DUPLICATE KEY UPDATE name=VALUES(name), color=VALUES(color);

INSERT INTO file_tags (file_id, tag_id) VALUES
(1, 1), -- Corporate Policy: Important
(1, 2), -- Corporate Policy: Policy
(2, 3), -- Q1 Financial: Finance
(3, 4), -- Brand Banner: Marketing
(3, 5), -- Brand Banner: Design
(5, 6)  -- Requirements: Work in Progress
ON DUPLICATE KEY UPDATE file_id=VALUES(file_id);

SET FOREIGN_KEY_CHECKS = 1;
