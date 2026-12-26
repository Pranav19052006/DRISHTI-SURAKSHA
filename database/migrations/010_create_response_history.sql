-- ============================================================================
-- DRISHTI SURAKSHA - Safe Idempotent Migration 010
-- Creates ONLY the missing response_history table matching ResponseHistory.java.
-- Matches incidents.id = BIGINT UNSIGNED, users.id = BIGINT UNSIGNED, response_teams.id = BIGINT.
-- Does NOT drop, truncate, or modify any existing tables or records.
-- ============================================================================

USE drishti_suraksha;

CREATE TABLE IF NOT EXISTS response_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    incident_id BIGINT UNSIGNED NOT NULL,
    team_id BIGINT NULL,
    updated_by BIGINT UNSIGNED NULL,
    previous_status VARCHAR(40) NULL,
    new_status VARCHAR(40) NOT NULL,
    remarks TEXT NULL,
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_response_history_incident FOREIGN KEY (incident_id)
        REFERENCES incidents(id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_response_history_team FOREIGN KEY (team_id)
        REFERENCES response_teams(id) ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT fk_response_history_user FOREIGN KEY (updated_by)
        REFERENCES users(id) ON DELETE SET NULL ON UPDATE CASCADE,
    INDEX idx_response_history_incident_id (incident_id),
    INDEX idx_response_history_updated_at (updated_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
