-- ============================================================================
-- DRISHTI SURAKSHA - Safe Idempotent Migration 005
-- Creates ONLY the missing response_teams table matching ResponseTeam.java.
-- Does NOT drop, truncate, or modify any existing tables or records.
-- ============================================================================

USE drishti_suraksha;

CREATE TABLE IF NOT EXISTS response_teams (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    team_name VARCHAR(120) NOT NULL,
    team_type ENUM('AMBULANCE', 'FIRE_BRIGADE', 'POLICE') NOT NULL,
    contact_number VARCHAR(20) NOT NULL,
    availability_status ENUM('AVAILABLE', 'BUSY', 'OFFLINE') NOT NULL DEFAULT 'AVAILABLE',
    current_latitude DECIMAL(10, 7) NULL,
    current_longitude DECIMAL(10, 7) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    INDEX idx_response_teams_type (team_type),
    INDEX idx_response_teams_availability (availability_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
