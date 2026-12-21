-- ============================================================
-- PHASE 4: Login History Audit Table
-- Migration: Add login_history table
-- ============================================================

USE file_management_system;

CREATE TABLE IF NOT EXISTS login_history (
    login_id       INT          NOT NULL AUTO_INCREMENT,
    user_id        INT          NULL,
    login_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    logout_time    DATETIME     NULL,
    login_status   VARCHAR(20)  NOT NULL, -- 'SUCCESS', 'FAILED'
    ip_address     VARCHAR(45)  NULL,
    failure_reason VARCHAR(255) NULL,

    PRIMARY KEY (login_id),

    CONSTRAINT fk_lh_user
        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL,

    INDEX idx_lh_user (user_id),
    INDEX idx_lh_time (login_time DESC)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci
  COMMENT='Stores user authentication attempts and session duration';

SELECT 'Phase 4 migration complete: login_history table created.' AS status;
