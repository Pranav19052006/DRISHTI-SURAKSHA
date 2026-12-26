# DRISHTI SURAKSHA — Database Entity-Relationship Diagram

This Mermaid ER diagram reflects the 12-table relational schema implemented in [`database/schema.sql`](../../database/schema.sql).

```mermaid
erDiagram
    users ||--o{ incident_verifications : "verifies (verified_by)"
    users ||--o{ dispatch_requests : "requests (requested_by)"
    users ||--o{ incident_evidence : "uploads (uploaded_by)"
    users ||--o{ response_history : "updates (updated_by)"
    users ||--o{ system_logs : "triggers (user_id)"
    users ||--o{ system_settings : "configures (updated_by)"

    cameras ||--o{ incidents : "captures (camera_id)"
    cameras ||--o{ ai_detections : "generates (camera_id)"

    incidents ||--o{ ai_detections : "linked to (incident_id)"
    incidents ||--o{ emergency_alerts : "triggers (incident_id)"
    incidents ||--o{ incident_verifications : "audited by (incident_id)"
    incidents ||--o{ dispatch_requests : "dispatched via (incident_id)"
    incidents ||--o{ incident_evidence : "documented by (incident_id)"
    incidents ||--o{ response_history : "tracks (incident_id)"

    response_teams ||--o{ dispatch_requests : "assigned to (team_id)"
    response_teams ||--o{ response_history : "involved in (team_id)"

    users {
        BIGINT id PK
        VARCHAR full_name
        VARCHAR email UK
        VARCHAR password_hash
        VARCHAR phone_number
        ENUM role
        ENUM account_status
        DATETIME created_at
        DATETIME updated_at
    }

    cameras {
        BIGINT id PK
        VARCHAR camera_name
        VARCHAR camera_code UK
        VARCHAR location_name
        DECIMAL latitude
        DECIMAL longitude
        VARCHAR stream_url
        ENUM camera_status
        DATETIME created_at
        DATETIME updated_at
    }

    incidents {
        BIGINT id PK
        VARCHAR incident_code UK
        BIGINT camera_id FK
        ENUM incident_type
        TEXT description
        ENUM severity
        DECIMAL latitude
        DECIMAL longitude
        ENUM incident_status
        DATETIME detected_at
        DATETIME verified_at
        DATETIME resolved_at
        DATETIME created_at
        DATETIME updated_at
    }

    ai_detections {
        BIGINT id PK
        BIGINT camera_id FK
        BIGINT incident_id FK
        VARCHAR detection_type
        VARCHAR model_name
        DECIMAL confidence_score
        JSON detection_details
        VARCHAR evidence_path
        DATETIME detected_at
        DATETIME created_at
    }

    emergency_alerts {
        BIGINT id PK
        BIGINT incident_id FK
        VARCHAR alert_type
        TEXT message
        ENUM recipient_role
        ENUM alert_status
        DATETIME created_at
        DATETIME acknowledged_at
    }

    incident_verifications {
        BIGINT id PK
        BIGINT incident_id FK
        BIGINT verified_by FK
        ENUM verification_status
        TEXT remarks
        DATETIME verified_at
    }

    response_teams {
        BIGINT id PK
        VARCHAR team_name
        ENUM team_type
        VARCHAR contact_number
        ENUM availability_status
        DECIMAL current_latitude
        DECIMAL current_longitude
        DATETIME created_at
        DATETIME updated_at
    }

    dispatch_requests {
        BIGINT id PK
        BIGINT incident_id FK
        BIGINT team_id FK
        BIGINT requested_by FK
        ENUM dispatch_status
        DATETIME request_time
        DATETIME assigned_at
        DATETIME completed_at
        TEXT dispatch_notes
    }

    incident_evidence {
        BIGINT id PK
        BIGINT incident_id FK
        BIGINT uploaded_by FK
        VARCHAR file_name
        VARCHAR file_path
        VARCHAR file_type
        BIGINT file_size
        TEXT evidence_description
        DATETIME uploaded_at
    }

    response_history {
        BIGINT id PK
        BIGINT incident_id FK
        BIGINT team_id FK
        BIGINT updated_by FK
        VARCHAR previous_status
        VARCHAR new_status
        TEXT remarks
        DATETIME updated_at
    }

    system_logs {
        BIGINT id PK
        BIGINT user_id FK
        VARCHAR action_type
        VARCHAR module_name
        TEXT description
        VARCHAR ip_address
        DATETIME created_at
    }

    system_settings {
        BIGINT id PK
        VARCHAR setting_key UK
        VARCHAR setting_value
        TEXT description
        BIGINT updated_by FK
        DATETIME updated_at
    }
```
