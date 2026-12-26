# DRISHTI SURAKSHA — Frontend-to-Backend API Integration Mapping

**Base URL:** `http://localhost:8080/api/v1` (configured in `frontend/assets/js/config.js`)  
**Authentication:** Stateless JWT Bearer token (`Authorization: Bearer <accessToken>`) stored in `sessionStorage` for the active browser tab.

---

## 1. Endpoint Mapping

| Frontend Page | API Endpoint | Method | Required Role | Notes |
| :--- | :--- | :--- | :--- | :--- |
| `login.html` | `/auth/login` | `POST` | Public | Returns `{ accessToken, tokenType, expiresIn, user }`. |
| All Protected Pages | `/auth/me` | `GET` | Any Authenticated | Validates session & retrieves current user profile. |
| All Protected Pages | `/auth/logout` | `POST` | Any Authenticated | Revokes JWT `jti` on the backend and clears `sessionStorage`. |
| `dashboard.html` | `/dashboard/summary` | `GET` | `ADMIN`, `OPERATOR` | 6 KPI counts from MySQL. |
| `dashboard.html`, `analytics.html` | `/dashboard/incidents-by-severity` | `GET` | `ADMIN`, `OPERATOR` | Map of severity -> count for Chart.js. |
| `dashboard.html`, `analytics.html` | `/dashboard/incidents-by-type` | `GET` | `ADMIN`, `OPERATOR` | Map of incidentType -> count for Chart.js. |
| `dashboard.html` | `/dashboard/recent-incidents` | `GET` | `ADMIN`, `OPERATOR` | Latest 10 incidents. |
| `live-monitoring.html`, `cameras.html`, `emergency-map.html` | `/cameras` | `GET` | `ADMIN`, `OPERATOR` | Paginated camera list. |
| `cameras.html` | `/cameras` | `POST` | `ADMIN` | Register new camera. |
| `cameras.html` | `/cameras/{id}/status` | `PATCH` | `ADMIN` | Update `ONLINE`/`OFFLINE`/`MAINTENANCE`. |
| `incidents.html`, `emergency-map.html`, `analytics.html` | `/incidents` | `GET` | `ADMIN`, `OPERATOR` | Paginated incidents + status/severity/type filters. |
| `incident-details.html` | `/incidents/{id}` | `GET` | `ADMIN`, `OPERATOR` | Single incident detail. |
| `incident-details.html` | `/incidents/{id}/verify` | `POST` | `ADMIN`, `OPERATOR` | Marks incident `VERIFIED`. |
| `incident-details.html` | `/incidents/{id}/mark-false-alarm` | `POST` | `ADMIN`, `OPERATOR` | Marks incident `FALSE_ALARM`. |
| `incident-details.html` | `/incidents/{id}/request-review` | `POST` | `ADMIN`, `OPERATOR` | Flags incident `NEEDS_REVIEW`. |
| `live-monitoring.html`, `ai-detections.html`, `incident-details.html` | `/ai/detections` | `GET` | `ADMIN`, `OPERATOR` | Raw AI detections (also `/camera/{id}`, `/incident/{id}`). |
| `evidence.html`, `incident-details.html` | `/incidents/{id}/evidence` | `GET`, `POST` | `ADMIN`, `OPERATOR` | Metadata only; binary file upload is not yet implemented. |
| `dispatch.html`, `emergency-map.html` | `/dispatch` | `GET`, `POST` | `ADMIN`, `OPERATOR` | Simulated dispatch management. |
| `dispatch.html` | `/dispatch/{id}/approve`, `/assign/{teamId}`, `/status`, `/cancel` | `PATCH` | `ADMIN`, `OPERATOR` | Simulated dispatch lifecycle. |
| `response-teams.html`, `dispatch.html`, `emergency-map.html` | `/response-teams` | `GET` | `ADMIN`, `OPERATOR` | List teams (`/available` for available teams). |
| `response-teams.html` | `/response-teams`, `/{id}/availability` | `POST`, `PATCH` | `ADMIN` | Register team & update availability. |
| `users.html` | `/users`, `/users/{id}`, `/users/{id}/status` | `GET`, `POST`, `PUT`, `PATCH` | `ADMIN` | Admin user management. |
| `responder-dashboard.html` | `/dispatch/my` | `GET` | `RESPONDER` | Assigned dispatches for authenticated responder. |
| `responder-dashboard.html` | `/dispatch/{id}/status` | `PATCH` | `RESPONDER` | Update to `EN_ROUTE`, `ARRIVED`, `COMPLETED`. |

---

## 2. Backend Endpoints Not Yet Implemented (Explicit Dependencies)

The frontend renders honest "Not Yet Available" states for these rather than fabricating data:

1. **System Logs (`GET /api/v1/system-logs`)** — Needed for the System Activity panel on `dashboard.html`.
2. **System Settings (`GET/PUT /api/v1/settings`)** — Needed for `settings.html` to persist configuration to `system_settings`.
3. **Binary Evidence Upload (`POST /api/v1/incidents/{id}/evidence/upload`)** — Currently only metadata registration exists.
4. **Verification & Response History List Endpoints** (`GET /api/v1/incidents/{id}/verifications`, `GET /api/v1/incidents/{id}/history`) — Needed for full timeline rendering on `incident-details.html`.
