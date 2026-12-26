-- ============================================================================
-- DRISHTI SURAKSHA - Safe Idempotent Migration 004
-- Creates ONLY the missing ai_detections table matching AiDetection.java
-- and database/schema.sql. Does NOT drop, truncate, or modify existing tables.
-- ============================================================================

USE drishti_suraksha;

CREATE TABLE IF NOT EXISTS ai_detections (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    camera_id BIGINT NOT NULL,
    incident_id BIGINT UNSIGNED NULL,
    detection_type VARCHAR(80) NOT NULL,
    model_name VARCHAR(100) NOT NULL,
    confidence_score DECIMAL(5, 4) NOT NULL,
    detection_details JSON NULL,
    evidence_path VARCHAR(500) NULL,
    detected_at DATETIME(6) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT chk_ai_detections_confidence CHECK (confidence_score >= 0.0000 AND confidence_score <= 1.0000),
    CONSTRAINT fk_ai_detections_camera FOREIGN KEY (camera_id)
        REFERENCES cameras(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_ai_detections_incident FOREIGN KEY (incident_id)
        REFERENCES incidents(id) ON DELETE SET NULL ON UPDATE CASCADE,
    INDEX idx_ai_detections_camera_id (camera_id),
    INDEX idx_ai_detections_incident_id (incident_id),
    INDEX idx_ai_detections_detected_at (detected_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
