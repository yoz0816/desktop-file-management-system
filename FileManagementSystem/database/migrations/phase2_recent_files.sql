-- ============================================================
-- PHASE 2: Recently Accessed Files
-- Migration: Add recent_files table
-- Run: mysql -u root -pYourPassword file_management_system < database/migrations/phase2_recent_files.sql
-- ============================================================

USE file_management_system;

-- Create recent_files table (safe: only creates if it doesn't exist)
CREATE TABLE IF NOT EXISTS recent_files (
    recent_id    INT            NOT NULL AUTO_INCREMENT,
    user_id      INT            NOT NULL,
    file_id      INT            NOT NULL,
    action_type  VARCHAR(30)    NOT NULL, -- 'OPENED', 'DOWNLOADED', 'MODIFIED'
    accessed_at  TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (recent_id),

    -- Ensures a user's most recent interaction of each type for a file is updated
    UNIQUE KEY uq_user_file_action (user_id, file_id, action_type),

    CONSTRAINT fk_recent_user
        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_recent_file
        FOREIGN KEY (file_id) REFERENCES files(id) ON DELETE CASCADE,

    INDEX idx_recent_user_time (user_id, accessed_at DESC)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci
  COMMENT='Tracks user interactions with files: OPENED, DOWNLOADED, MODIFIED';

SELECT 'Phase 2 migration complete: recent_files table created.' AS status;
