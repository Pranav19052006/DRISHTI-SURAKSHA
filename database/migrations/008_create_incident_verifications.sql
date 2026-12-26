-- ============================================================================
-- DRISHTI SURAKSHA - Safe Idempotent Migration 008
-- Creates ONLY the missing incident_verifications table matching IncidentVerification.java.
-- Matches existing incidents.id = BIGINT UNSIGNED and users.id = BIGINT UNSIGNED.
-- Does NOT drop, truncate, or modify any existing tables or records.
-- ============================================================================

USE drishti_suraksha;

CREATE TABLE IF NOT EXISTS incident_verifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    incident_id BIGINT UNSIGNED NOT NULL,
    verified_by BIGINT UNSIGNED NOT NULL,
    verification_status ENUM('VERIFIED', 'FALSE_ALARM', 'NEEDS_REVIEW') NOT NULL,
    remarks TEXT NULL,
    verified_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_incident_verifications_incident FOREIGN KEY (incident_id)
        REFERENCES incidents(id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_incident_verifications_user FOREIGN KEY (verified_by)
        REFERENCES users(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    INDEX idx_incident_verifications_incident_id (incident_id),
    INDEX idx_incident_verifications_verified_by (verified_by)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
