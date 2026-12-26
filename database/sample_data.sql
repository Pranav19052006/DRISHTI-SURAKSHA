-- ============================================================================
-- DRISHTI SURAKSHA - Demonstration Sample Data (Part 2)
--
-- IMPORTANT NOTES:
--   1. All records below are FICTIONAL demonstration data for academic testing.
--   2. Camera coordinates are demonstration coordinates, not real CCTV sites.
--   3. Passwords are stored strictly as BCrypt hashes (never plain text).
--   4. Response teams and dispatch records are simulated.
-- ============================================================================

USE drishti_suraksha;

-- ----------------------------------------------------------------------------
-- 1. System Users (3 demonstration accounts)
-- ----------------------------------------------------------------------------
INSERT INTO users (id, full_name, email, password_hash, phone_number, role, account_status)
VALUES
    (1, 'Aarav Sharma (Demo Admin)', 'admin.demo@drishtisuraksha.local',
     '$2a$10$agabrdudX0QyURwfvxIPyukeLcNnF7IjOweRFNO0UwaKRIGEFYRt.', '+91-90000-00001', 'ADMIN', 'ACTIVE'),
    (2, 'Priya Verma (Demo Operator)', 'operator.demo@drishtisuraksha.local',
     '$2a$10$8CKBZPhq2vApf1nmqUFJkuS9wH.tl24NO2hEh7PwZTiOSp4994rgi', '+91-90000-00002', 'OPERATOR', 'ACTIVE'),
    (3, 'Rohan Nair (Demo Responder)', 'responder.demo@drishtisuraksha.local',
     '$2a$10$IZowI5ckntZtNvapDRyg6OGgtolGD5yJfcvae7QxAuQBTLyT/QQXm', '+91-90000-00003', 'RESPONDER', 'ACTIVE');

-- ----------------------------------------------------------------------------
-- 2. CCTV Cameras (3 fictional demonstration locations)
-- ----------------------------------------------------------------------------
INSERT INTO cameras (id, camera_name, camera_code, location_name, latitude, longitude, stream_url, camera_status)
VALUES
    (1, 'Demo Junction Cam 01', 'CAM-DEMO-001', 'Demo Sector 1 - North Intersection (Fictional)',
     28.6139000, 77.2090000, 'rtsp://demo-stream.local/cam01', 'ONLINE'),
    (2, 'Demo Plaza Cam 02', 'CAM-DEMO-002', 'Demo Sector 2 - Central Market Square (Fictional)',
     28.6219000, 77.2185000, 'rtsp://demo-stream.local/cam02', 'ONLINE'),
    (3, 'Demo Campus Gate Cam 03', 'CAM-DEMO-003', 'Demo Sector 3 - East Walkway (Fictional)',
     28.6085000, 77.2250000, 'rtsp://demo-stream.local/cam03', 'MAINTENANCE');

-- ----------------------------------------------------------------------------
-- 3. Incidents (3 incidents with varied statuses & severities)
-- ----------------------------------------------------------------------------
INSERT INTO incidents (
    id, incident_code, camera_id, incident_type, description, severity,
    latitude, longitude, incident_status, detected_at, verified_at, resolved_at
)
VALUES
    (1, 'INC-2026-0001', 1, 'ACCIDENT',
     'Suspected two-vehicle collision observed at Demo Sector 1 intersection; awaiting operator verification.',
     'HIGH', 28.6139000, 77.2090000, 'PENDING_VERIFICATION',
     '2026-12-24 05:30:00.000000', NULL, NULL),
    (2, 'INC-2026-0002', 2, 'FIRE',
     'Verified smoke and flame signature near Demo Sector 2 loading bay; simulated fire unit assigned.',
     'CRITICAL', 28.6219000, 77.2185000, 'TEAM_ASSIGNED',
     '2026-12-24 04:45:00.000000', '2026-12-24 04:47:30.000000', NULL),
    (3, 'INC-2026-0003', 1, 'SMOKE',
     'Brief exhaust plume initially flagged as smoke; verified as false alarm by operator.',
     'LOW', 28.6139000, 77.2090000, 'FALSE_ALARM',
     '2026-12-24 03:15:00.000000', '2026-12-24 03:18:00.000000', '2026-12-24 03:18:00.000000');

-- ----------------------------------------------------------------------------
-- 4. AI Detections (raw observations; includes non-incident vehicle observation)
-- ----------------------------------------------------------------------------
INSERT INTO ai_detections (
    id, camera_id, incident_id, detection_type, model_name, confidence_score,
    detection_details, evidence_path, detected_at
)
VALUES
    (1, 1, 1, 'VEHICLE_COLLISION_CANDIDATE', 'yolov8-safety-demo', 0.8750,
     JSON_OBJECT('vehicles_detected', 2, 'stationary_seconds', 18, 'frame_id', 4421),
     '/evidence/demo/cam01_frame4421.jpg', '2026-12-24 05:30:00.000000'),
    (2, 2, 2, 'FIRE_AND_SMOKE', 'fire-net-demo-v1', 0.9420,
     JSON_OBJECT('flame_area_ratio', 0.14, 'smoke_density', 'high', 'frame_id', 1908),
     '/evidence/demo/cam02_frame1908.jpg', '2026-12-24 04:45:00.000000'),
    (3, 1, 3, 'SMOKE_CANDIDATE', 'fire-net-demo-v1', 0.6120,
     JSON_OBJECT('smoke_density', 'low', 'duration_seconds', 4, 'frame_id', 1022),
     '/evidence/demo/cam01_frame1022.jpg', '2026-12-24 03:15:00.000000'),
    (4, 2, NULL, 'VEHICLE_TRAFFIC_FLOW', 'yolov8-safety-demo', 0.9600,
     JSON_OBJECT('vehicles_detected', 5, 'note', 'Routine traffic observation, not an incident'),
     NULL, '2026-12-24 05:40:00.000000');

-- ----------------------------------------------------------------------------
-- 5. Emergency Alerts
-- ----------------------------------------------------------------------------
INSERT INTO emergency_alerts (
    id, incident_id, alert_type, message, recipient_role, alert_status, acknowledged_at
)
VALUES
    (1, 1, 'VERIFICATION_REQUIRED',
     'Suspected collision INC-2026-0001 at Demo Sector 1 requires human verification.',
     'OPERATOR', 'SENT', NULL),
    (2, 2, 'CRITICAL_INCIDENT_CONFIRMED',
     'Verified fire incident INC-2026-0002 at Demo Sector 2. Simulated dispatch initiated.',
     'RESPONDER', 'ACKNOWLEDGED', '2026-12-24 04:48:15.000000');

-- ----------------------------------------------------------------------------
-- 6. Incident Verifications (append-only decision history)
-- ----------------------------------------------------------------------------
INSERT INTO incident_verifications (
    id, incident_id, verified_by, verification_status, remarks, verified_at
)
VALUES
    (1, 2, 2, 'NEEDS_REVIEW',
     'Initial frame checked; zooming in on loading bay feed.', '2026-12-24 04:46:10.000000'),
    (2, 2, 2, 'VERIFIED',
     'Confirmed visible flames and dense smoke on Demo Plaza Cam 02.', '2026-12-24 04:47:30.000000'),
    (3, 3, 2, 'FALSE_ALARM',
     'Vehicle exhaust plume dissipated immediately; no fire hazard.', '2026-12-24 03:18:00.000000');

-- ----------------------------------------------------------------------------
-- 7. Simulated Response Teams (3 academic demonstration units)
-- ----------------------------------------------------------------------------
INSERT INTO response_teams (
    id, team_name, team_type, contact_number, availability_status, current_latitude, current_longitude
)
VALUES
    (1, 'Demo Ambulance Alpha (Simulated)', 'AMBULANCE', '+91-90000-10001',
     'AVAILABLE', 28.6150000, 77.2100000),
    (2, 'Demo Fire Unit Bravo (Simulated)', 'FIRE_BRIGADE', '+91-90000-10002',
     'BUSY', 28.6215000, 77.2180000),
    (3, 'Demo Patrol Charlie (Simulated)', 'POLICE', '+91-90000-10003',
     'AVAILABLE', 28.6100000, 77.2200000);

-- ----------------------------------------------------------------------------
-- 8. Simulated Dispatch Requests
-- ----------------------------------------------------------------------------
INSERT INTO dispatch_requests (
    id, incident_id, team_id, requested_by, dispatch_status, request_time, assigned_at, dispatch_notes
)
VALUES
    (1, 2, 2, 2, 'TEAM_ASSIGNED', '2026-12-24 04:48:00.000000', '2026-12-24 04:48:30.000000',
     'Simulated fire unit assigned to verified incident INC-2026-0002.');

-- ----------------------------------------------------------------------------
-- 9. Incident Evidence Metadata
-- ----------------------------------------------------------------------------
INSERT INTO incident_evidence (
    id, incident_id, uploaded_by, file_name, file_path, file_type, file_size, evidence_description
)
VALUES
    (1, 1, 2, 'cam01_frame4421.jpg', '/evidence/demo/cam01_frame4421.jpg', 'image/jpeg', 245760,
     'AI-captured snapshot of suspected intersection collision.'),
    (2, 2, 2, 'cam02_frame1908.jpg', '/evidence/demo/cam02_frame1908.jpg', 'image/jpeg', 312400,
     'Confirmed fire and smoke snapshot from Demo Plaza Cam 02.');

-- ----------------------------------------------------------------------------
-- 10. Response History
-- ----------------------------------------------------------------------------
INSERT INTO response_history (
    id, incident_id, team_id, updated_by, previous_status, new_status, remarks, updated_at
)
VALUES
    (1, 2, NULL, 2, 'DETECTED', 'PENDING_VERIFICATION',
     'Alert queued for operator review.', '2026-12-24 04:45:15.000000'),
    (2, 2, NULL, 2, 'PENDING_VERIFICATION', 'VERIFIED',
     'Operator verified fire incident.', '2026-12-24 04:47:30.000000'),
    (3, 2, 2, 2, 'VERIFIED', 'TEAM_ASSIGNED',
     'Simulated Demo Fire Unit Bravo assigned.', '2026-12-24 04:48:30.000000');

-- ----------------------------------------------------------------------------
-- 11. System Logs (no passwords, tokens, or secrets)
-- ----------------------------------------------------------------------------
INSERT INTO system_logs (
    id, user_id, action_type, module_name, description, ip_address
)
VALUES
    (1, 1, 'CAMERA_REGISTERED', 'CAMERA_MANAGEMENT',
     'Registered demonstration camera CAM-DEMO-001.', '127.0.0.1'),
    (2, 2, 'INCIDENT_VERIFIED', 'INCIDENT_VERIFICATION',
     'Operator verified incident INC-2026-0002.', '127.0.0.1'),
    (3, 2, 'DISPATCH_APPROVED', 'SIMULATED_DISPATCH',
     'Simulated dispatch assigned Demo Fire Unit Bravo to INC-2026-0002.', '127.0.0.1');

-- ----------------------------------------------------------------------------
-- 12. System Settings (non-secret configuration parameters)
-- ----------------------------------------------------------------------------
INSERT INTO system_settings (setting_key, setting_value, description, updated_by)
VALUES
    ('ai.confidence.threshold', '0.75',
     'Minimum AI confidence score (0.0 - 1.0) required to flag a suspected incident.', 1),
    ('incident.duplicate.interval.seconds', '120',
     'Time window in seconds to suppress duplicate incident creation for the same camera.', 1),
    ('alerts.operator.enabled', 'true',
     'Enable emergency alert generation for operators on suspected incidents.', 1),
    ('evidence.max.upload.bytes', '10485760',
     'Maximum allowed evidence file size in bytes (10 MB).', 1);
