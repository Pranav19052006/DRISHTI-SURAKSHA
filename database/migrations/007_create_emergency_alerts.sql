-- ============================================================================
-- DRISHTI SURAKSHA - Safe Idempotent Migration 007
-- Creates ONLY the missing emergency_alerts table matching EmergencyAlert.java.
-- Matches existing incidents.id = BIGINT UNSIGNED.
-- Does NOT drop, truncate, or modify any existing tables or records.
-- ============================================================================

USE drishti_suraksha;

CREATE TABLE IF NOT EXISTS emergency_alerts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    incident_id BIGINT UNSIGNED NOT NULL,
    alert_type VARCHAR(60) NOT NULL,
    message TEXT NOT NULL,
    recipient_role ENUM('ADMIN', 'OPERATOR', 'RESPONDER') NOT NULL,
    alert_status ENUM('PENDING', 'SENT', 'ACKNOWLEDGED', 'FAILED') NOT NULL DEFAULT 'PENDING',
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    acknowledged_at DATETIME(6) NULL,
    CONSTRAINT fk_emergency_alerts_incident FOREIGN KEY (incident_id)
        REFERENCES incidents(id) ON DELETE CASCADE ON UPDATE CASCADE,
    INDEX idx_emergency_alerts_incident_id (incident_id),
    INDEX idx_emergency_alerts_status (alert_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
