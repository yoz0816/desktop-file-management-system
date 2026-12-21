-- ============================================================
-- PHASE 1: Favorites / Starred Files
-- Migration: Add favorites table
-- Run: mysql -u root -pYourPassword file_management_system < database/migrations/phase1_favorites.sql
-- ============================================================

USE file_management_system;

-- Create favorites table (safe: only creates if it doesn't exist)
CREATE TABLE IF NOT EXISTS favorites (
    favorite_id  INT            NOT NULL AUTO_INCREMENT,
    user_id      INT            NOT NULL,
    file_id      INT            NOT NULL,
    created_at   TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (favorite_id),

    -- A user can only star the same file once
    UNIQUE KEY uq_user_file (user_id, file_id),

    -- Foreign keys ensure referential integrity
    CONSTRAINT fk_fav_user
        FOREIGN KEY (user_id)  REFERENCES users(id)  ON DELETE CASCADE,
    CONSTRAINT fk_fav_file
        FOREIGN KEY (file_id)  REFERENCES files(id)   ON DELETE CASCADE,

    -- Index for fast lookup: "all favorites for user X"
    INDEX idx_fav_user (user_id),

    -- Index for fast lookup: "is file Y starred by user X"
    INDEX idx_fav_file (file_id)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci
  COMMENT='Stores user-starred / favorite file associations';

SELECT 'Phase 1 migration complete: favorites table created.' AS status;
