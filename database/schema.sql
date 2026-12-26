-- ============================================================================
-- DRISHTI SURAKSHA - MySQL 8 Database Schema (Part 2)
-- AI-Powered Integrated Public Safety & Emergency Response System
-- Tagline: Detect • Alert • Respond • Save Lives.
--
-- Conventions:
--   - Storage Engine: InnoDB (supports transactions & foreign key integrity)
--   - Character Set: utf8mb4 / utf8mb4_unicode_ci
--   - Timestamps: Stored in UTC (DATETIME(6)); JDBC URL sets serverTimezone=UTC
--   - Coordinates: DECIMAL(10, 7) for latitude and longitude
--   - Safe Execution: Uses IF NOT EXISTS; no destructive DROP DATABASE statements
-- ============================================================================

CREATE DATABASE IF NOT EXISTS drishti_suraksha
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE drishti_suraksha;

-- ----------------------------------------------------------------------------
-- TABLE 1: users
-- Stores registered system users (Admin, Operator, Responder).
-- Passwords must be stored as BCrypt hashes, never plain text.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(180) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    phone_number VARCHAR(20) NULL,
    role ENUM('ADMIN', 'OPERATOR', 'RESPONDER') NOT NULL,
    account_status ENUM('ACTIVE', 'INACTIVE', 'BLOCKED') NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_users_email UNIQUE (email),
    INDEX idx_users_role (role),
    INDEX idx_users_account_status (account_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- TABLE 2: cameras
-- Stores registered CCTV camera metadata and demonstration coordinates.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cameras (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    camera_name VARCHAR(120) NOT NULL,
    camera_code VARCHAR(50) NOT NULL,
    location_name VARCHAR(200) NOT NULL,
    latitude DECIMAL(10, 7) NOT NULL,
    longitude DECIMAL(10, 7) NOT NULL,
    stream_url VARCHAR(500) NULL,
    camera_status ENUM('ONLINE', 'OFFLINE', 'MAINTENANCE') NOT NULL DEFAULT 'ONLINE',
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_cameras_code UNIQUE (camera_code),
    INDEX idx_cameras_status (camera_status),
    INDEX idx_cameras_coords (latitude, longitude)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- TABLE 3: incidents
-- Stores suspected and human-verified emergency incidents.
-- Business Rule: An AI detection is not automatically a verified emergency;
-- human operator verification is required before dispatch approval.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS incidents (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    incident_code VARCHAR(50) NOT NULL,
    camera_id BIGINT NOT NULL,
    incident_type ENUM(
        'ACCIDENT',
        'FIRE',
        'SMOKE',
        'FALL',
        'CROWD_DISTURBANCE',
        'SUSPECTED_PHYSICAL_ALTERCATION',
        'OTHER'
    ) NOT NULL,
    description TEXT NULL,
    severity ENUM('LOW', 'MEDIUM', 'HIGH', 'CRITICAL') NOT NULL DEFAULT 'MEDIUM',
    latitude DECIMAL(10, 7) NOT NULL,
    longitude DECIMAL(10, 7) NOT NULL,
    incident_status ENUM(
        'DETECTED',
        'PENDING_VERIFICATION',
        'VERIFIED',
        'DISPATCH_REQUESTED',
        'TEAM_ASSIGNED',
        'RESPONSE_IN_PROGRESS',
        'RESOLVED',
        'FALSE_ALARM'
    ) NOT NULL DEFAULT 'DETECTED',
    detected_at DATETIME(6) NOT NULL,
    verified_at DATETIME(6) NULL,
    resolved_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_incidents_code UNIQUE (incident_code),
    CONSTRAINT fk_incidents_camera FOREIGN KEY (camera_id)
        REFERENCES cameras(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    INDEX idx_incidents_camera_id (camera_id),
    INDEX idx_incidents_status (incident_status),
    INDEX idx_incidents_severity (severity),
    INDEX idx_incidents_detected_at (detected_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- TABLE 4: ai_detections
-- Stores raw AI observations separately from confirmed incidents.
-- Confidence score is constrained between 0.0000 and 1.0000.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS ai_detections (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    camera_id BIGINT NOT NULL,
    incident_id BIGINT NULL,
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

-- ----------------------------------------------------------------------------
-- TABLE 5: emergency_alerts
-- Stores system-generated alerts linked to incidents.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS emergency_alerts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    incident_id BIGINT NOT NULL,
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

-- ----------------------------------------------------------------------------
-- TABLE 6: incident_verifications
-- Append-only audit trail of operator verification decisions.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS incident_verifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    incident_id BIGINT NOT NULL,
    verified_by BIGINT NOT NULL,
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

-- ----------------------------------------------------------------------------
-- TABLE 7: response_teams
-- Stores simulated emergency response teams for academic demonstration.
-- ----------------------------------------------------------------------------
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

-- ----------------------------------------------------------------------------
-- TABLE 8: dispatch_requests
-- Stores simulated emergency dispatch requests. Never contacts real services.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS dispatch_requests (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    incident_id BIGINT NOT NULL,
    team_id BIGINT NOT NULL,
    requested_by BIGINT NOT NULL,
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

-- ----------------------------------------------------------------------------
-- TABLE 9: incident_evidence
-- Stores file metadata references (snapshots, clips, documents), not BLOBs.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS incident_evidence (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    incident_id BIGINT NOT NULL,
    uploaded_by BIGINT NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    file_path VARCHAR(500) NOT NULL,
    file_type VARCHAR(80) NOT NULL,
    file_size BIGINT NOT NULL,
    evidence_description TEXT NULL,
    uploaded_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT chk_incident_evidence_file_size CHECK (file_size >= 0),
    CONSTRAINT fk_incident_evidence_incident FOREIGN KEY (incident_id)
        REFERENCES incidents(id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_incident_evidence_user FOREIGN KEY (uploaded_by)
        REFERENCES users(id) ON DELETE RESTRICT ON UPDATE CASCADE,
    INDEX idx_incident_evidence_incident_id (incident_id),
    INDEX idx_incident_evidence_uploaded_by (uploaded_by)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- TABLE 10: response_history
-- Preserves chronological incident status transitions.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS response_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    incident_id BIGINT NOT NULL,
    team_id BIGINT NULL,
    updated_by BIGINT NULL,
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

-- ----------------------------------------------------------------------------
-- TABLE 11: system_logs
-- Records system audit events (logins, registrations, verifications, etc.).
-- Never stores passwords, tokens, or secrets.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS system_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NULL,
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

-- ----------------------------------------------------------------------------
-- TABLE 12: system_settings
-- Stores non-secret configurable platform parameters.
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS system_settings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    setting_key VARCHAR(100) NOT NULL,
    setting_value VARCHAR(500) NOT NULL,
    description TEXT NULL,
    updated_by BIGINT NULL,
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_system_settings_key UNIQUE (setting_key),
    CONSTRAINT fk_system_settings_user FOREIGN KEY (updated_by)
        REFERENCES users(id) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
