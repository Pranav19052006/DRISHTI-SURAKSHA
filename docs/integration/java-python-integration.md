# DRISHTI SURAKSHA — Java–Python AI Integration Guide (Part 7)

## 1. Architecture & Communication Flow

1. Frontend (`ai-detections.html`) uploads media to Java (`POST /api/v1/ai/analyze/image` or `/video`) with a valid `ADMIN` or `OPERATOR` JWT.
2. Java (`AiIntegrationService`) validates file extension, MIME type, size, and filename (preventing path traversal), then forwards multipart bytes to Python (`PythonAiClient` via `RestClient`).
3. Python (`http://127.0.0.1:8000`) runs OpenCV inference and returns standardized JSON (`incident_verified=false`, `human_verification_required=true`).
4. Java (`AiDetectionProcessingService`) validates the response, persists `AiDetection` in MySQL (`ai_detections`), and groups or creates a suspected `Incident` in `PENDING_VERIFICATION` status.
5. Human operators review and verify/dismiss the incident before any simulated dispatch can occur.

---

## 2. Integrated Java Endpoints (`/api/v1/ai`)

| Method | Endpoint | Roles | Purpose |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/v1/ai/health` | `ADMIN`, `OPERATOR` | Checks Python AI health with 10s failure cooldown (`AVAILABLE` / `DEGRADED` / `UNAVAILABLE`). |
| `GET` | `/api/v1/ai/info` | `ADMIN`, `OPERATOR` | Proxies Python service info & hardware details. |
| `GET` | `/api/v1/ai/models/status` | `ADMIN`, `OPERATOR` | Returns live Python model statuses. |
| `GET` | `/api/v1/ai/modules` | `ADMIN`, `OPERATOR` | Lists implemented Python detection modules. |
| `POST` | `/api/v1/ai/analyze/image` | `ADMIN`, `OPERATOR` | Uploads image -> Python -> saves detections & suspected incidents. |
| `POST` | `/api/v1/ai/analyze/video` | `ADMIN`, `OPERATOR` | Uploads video -> Python frame sampling -> saves observations. |

---

## 3. Environment Configuration (PowerShell)

```powershell
$env:DRISHTI_DB_USERNAME = "root"
$env:DRISHTI_DB_PASSWORD = "YOUR_MYSQL_PASSWORD"
$env:DRISHTI_JWT_SECRET  = "ReplaceWithAStrongRandomSecretKeyAtLeast32CharsLong!"
$env:AI_SERVICE_BASE_URL = "http://127.0.0.1:8000"
$env:AI_SERVICE_TIMEOUT  = "30000"
$env:AI_SERVICE_API_KEY  = "" # Optional shared internal key matching Python .env
```

---

## 4. Duplicate Detection Strategy

When a safety-relevant observation (`FIRE`, `SMOKE`, `FALL_INDICATOR`, `POSSIBLE_ACCIDENT_INDICATOR`, `CROWD_DENSITY_ELEVATED`) meets `LOW_CONFIDENCE` (`0.30`):
- Java queries `incidents` for an open incident of the same `camera_id` and `incident_type` within `AI_DUPLICATE_WINDOW_SECONDS` (default `120`s).
- If found, the new `AiDetection` is linked to that existing `Incident`.
- Otherwise, a new `Incident` is created in `PENDING_VERIFICATION` status along with `ResponseHistory` and an `OPERATOR` `EmergencyAlert`.
