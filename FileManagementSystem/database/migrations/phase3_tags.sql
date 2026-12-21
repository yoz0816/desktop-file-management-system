-- ============================================================
-- PHASE 3: Tags & Labels
-- Migration: Add tags and file_tags tables
-- Run: mysql -u root -pYourPassword file_management_system < database/migrations/phase3_tags.sql
-- ============================================================

USE file_management_system;

-- 1. Create tags table
CREATE TABLE IF NOT EXISTS tags (
    tag_id      INT            NOT NULL AUTO_INCREMENT,
    user_id     INT            NOT NULL,
    name        VARCHAR(50)    NOT NULL,
    color       VARCHAR(20)    NOT NULL DEFAULT '#3b82f6',
    created_at  TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (tag_id),

    -- Each user has uniquely named tags
    UNIQUE KEY uq_user_tag_name (user_id, name),

    CONSTRAINT fk_tag_user
        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,

    INDEX idx_tag_user (user_id)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci
  COMMENT='Custom user tags and label colors';

-- 2. Create file_tags association table
CREATE TABLE IF NOT EXISTS file_tags (
    file_id     INT            NOT NULL,
    tag_id      INT            NOT NULL,
    created_at  TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (file_id, tag_id),

    CONSTRAINT fk_ft_file
        FOREIGN KEY (file_id) REFERENCES files(id) ON DELETE CASCADE,
    CONSTRAINT fk_ft_tag
        FOREIGN KEY (tag_id)  REFERENCES tags(tag_id) ON DELETE CASCADE,

    INDEX idx_ft_tag (tag_id)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci
  COMMENT='Many-to-many relationship between files and tags';

SELECT 'Phase 3 migration complete: tags and file_tags tables created.' AS status;
