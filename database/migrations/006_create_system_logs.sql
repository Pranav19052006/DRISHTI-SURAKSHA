-- ============================================================================
-- DRISHTI SURAKSHA - Safe Idempotent Migration 006
-- Creates ONLY the missing system_logs table matching SystemLog.java.
-- Matches existing users.id = BIGINT UNSIGNED.
-- Does NOT drop, truncate, or modify any existing tables or records.
-- ============================================================================

USE drishti_suraksha;

CREATE TABLE IF NOT EXISTS system_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT UNSIGNED NULL,
    action_type VARCHAR(80) NOT NULL,
    module_name VARCHAR(80) NOT NULL,
    description TEXT NOT NULL,
    ip_address VARCHAR(45) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_system_logs_user FOREIGN KEY (user_id)
        REFERENCES users(id) ON DELETE SET NULL ON UPDATE CASCADE,
    INDEX idx_system_logs_user_id (user_id),
    INDEX idx_system_logs_action_type (action_type),
    INDEX idx_system_logs_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
