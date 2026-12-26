-- ============================================================================
-- DRISHTI SURAKSHA - Incremental Migration 002
-- Emergency Contacts, Contact Change History, and Outgoing Call Logs
-- Safe Execution: Uses IF NOT EXISTS and INSERT IGNORE; no DROP/TRUNCATE.
-- ============================================================================

USE drishti_suraksha;

CREATE TABLE IF NOT EXISTS emergency_contacts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    contact_category ENUM('POLICE', 'AMBULANCE', 'FIRE_SERVICE') NOT NULL,
    contact_name VARCHAR(120) NOT NULL,
    phone_number VARCHAR(20) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    updated_by BIGINT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_emergency_contacts_category UNIQUE (contact_category),
    CONSTRAINT fk_emergency_contacts_user FOREIGN KEY (updated_by)
        REFERENCES users(id) ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS emergency_contact_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    contact_id BIGINT NOT NULL,
    contact_category ENUM('POLICE', 'AMBULANCE', 'FIRE_SERVICE') NOT NULL,
    previous_number VARCHAR(20) NULL,
    new_number VARCHAR(20) NOT NULL,
    updated_by BIGINT NULL,
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_contact_history_contact FOREIGN KEY (contact_id)
        REFERENCES emergency_contacts(id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_contact_history_user FOREIGN KEY (updated_by)
        REFERENCES users(id) ON DELETE SET NULL ON UPDATE CASCADE,
    INDEX idx_contact_history_contact_id (contact_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS emergency_call_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    incident_id BIGINT NULL,
    emergency_category VARCHAR(60) NOT NULL,
    contact_category ENUM('POLICE', 'AMBULANCE', 'FIRE_SERVICE') NOT NULL,
    contact_number VARCHAR(20) NOT NULL,
    call_provider VARCHAR(40) NOT NULL,
    call_mode ENUM('TEST_MODE', 'LIVE_TWILIO') NOT NULL DEFAULT 'TEST_MODE',
    call_status ENUM('INITIATED', 'SIMULATED_SUCCESS', 'RINGING', 'COMPLETED', 'BUSY', 'NO_ANSWER', 'FAILED', 'REJECTED') NOT NULL,
    provider_reference_id VARCHAR(120) NULL,
    initiated_by BIGINT NULL,
    attempt_number INT NOT NULL DEFAULT 1,
    error_message VARCHAR(500) NULL,
    attempted_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_call_logs_incident FOREIGN KEY (incident_id)
        REFERENCES incidents(id) ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT fk_call_logs_user FOREIGN KEY (initiated_by)
        REFERENCES users(id) ON DELETE SET NULL ON UPDATE CASCADE,
    INDEX idx_call_logs_incident_id (incident_id),
    INDEX idx_call_logs_attempted_at (attempted_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- User-supplied TEST contact numbers (demonstration only)
INSERT IGNORE INTO emergency_contacts (contact_category, contact_name, phone_number, is_active)
VALUES
    ('POLICE', 'Police Test Contact (Demo)', '8271934776', TRUE),
    ('AMBULANCE', 'Ambulance Test Contact (Demo)', '8271934776', TRUE),
    ('FIRE_SERVICE', 'Fire Service Test Contact (Demo)', '8271934776', TRUE);
