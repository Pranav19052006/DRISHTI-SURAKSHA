-- ============================================================================
-- DRISHTI SURAKSHA - Safe Idempotent Migration 009
-- Creates ONLY the missing dispatch_requests table matching DispatchRequest.java.
-- Matches incidents.id = BIGINT UNSIGNED, users.id = BIGINT UNSIGNED, response_teams.id = BIGINT.
-- Does NOT drop, truncate, or modify any existing tables or records.
-- ============================================================================

USE drishti_suraksha;

CREATE TABLE IF NOT EXISTS dispatch_requests (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    incident_id BIGINT UNSIGNED NOT NULL,
    team_id BIGINT NOT NULL,
    requested_by BIGINT UNSIGNED NOT NULL,
    dispatch_status ENUM(
        'REQUESTED',
        'APPROVED',
        'TEAM_ASSIGNED',
        'EN_ROUTE',
        'ARRIVED',
        'COMPLETED',
        'CANCELLED'
    ) NOT NULL DEFAULT 'REQUESTED',
    request_time DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    assigned_at DATETIME(6) NULL,
    completed_at DATETIME(6) NULL,
    dispatch_notes TEXT NULL,
    CONSTRAINT fk_dispatch_requests_incident FOREIGN KEY (incident_id)
        REFERENCES incidents(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_dispatch_requests_team FOREIGN KEY (team_id)
        REFERENCES response_teams(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_dispatch_requests_user FOREIGN KEY (requested_by)
        REFERENCES users(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    INDEX idx_dispatch_requests_incident_id (incident_id),
    INDEX idx_dispatch_requests_team_id (team_id),
    INDEX idx_dispatch_requests_status (dispatch_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
