# Complete Project Error Audit — DRISHTI SURAKSHA

**Audit Date:** 2026-12-24  
**Mode:** Read-Only Inspection & Safe Verification (no application code or database records modified)

---

## 1. Summary Metrics

- **Total Issues Identified:** 9 (`1` CRITICAL, `2` HIGH, `4` MEDIUM, `2` LOW)
- **Java Compile (`mvn clean compile`):** **PASS** (`142` main files, `6.160 s`)
- **Java Unit Tests (`mvn test`):** **PASS** (`24/24` passed, `0` failures, `7.427 s`)
- **Python Syntax (`compileall`):** **PASS**
- **Python AI Tests (`pytest -v`):** **PASS** (`13/13` passed, `8.98 s`)
- **Frontend Local Link Check:** **PASS** (`18` HTML files, `0` missing local `href`/`src` links)
- **MySQL Service (`MySQL80`):** `Running` on port `3306`

---

## 2. Module Status Classification

| Module | Status | Notes |
| :--- | :--- | :--- |
| Frontend Static Assets & Links | **PASS** | All 18 HTML pages and 18 ES6 JS modules present with 0 broken local links. |
| Java Backend Compilation & Unit Tests | **PASS** | 142 source files compile; 24 unit tests pass. |
| Python AI Service | **PASS** | Syntax clean, 13/13 pytest tests pass; CV baselines are experimental. |
| MySQL Live Connectivity & Validation | **FAIL** | Blocked by unset `DRISHTI_DB_PASSWORD` / `DRISHTI_JWT_SECRET` in shell. |
| Live E2E (Frontend -> Java -> MySQL) | **NOT TESTED** | Cannot run live HTTP/DB E2E while backend is blocked on MySQL credentials. |
| Public User Role & Secondary Features | **PARTIALLY WORKING** | `PUBLIC_USER` role, `register.html`, `system-logs`, `settings`, binary evidence upload not implemented. |

---

## 3. Detailed Error Table

| ID | Module | File | Error | Severity | Recommended Fix |
| :- | :--- | :--- | :--- | :--- | :--- |
| ERR-01 | Database / Env | `backend/src/main/resources/application.properties` | `DRISHTI_DB_PASSWORD` and `DRISHTI_JWT_SECRET` are unset (`False`), causing MySQL `Access denied` and Hibernate startup failure. | **CRITICAL** | Set `DRISHTI_DB_USERNAME`, `DRISHTI_DB_PASSWORD`, and `DRISHTI_JWT_SECRET` in PowerShell (or `application-local.properties`, git-ignored) and test `mvn spring-boot:run`. |
| ERR-02 | Database / JPA | `backend/src/main/java/com/drishtisuraksha/backend/entity/*.java` | `ddl-auto=validate` has not been verified against the live 33-table `drishti_suraksha` schema; MySQL `ENUM` vs `VARCHAR` mismatches may occur. | **HIGH** | Run `mvn spring-boot:run` with DB credentials and align any mismatched `@Column` definitions if Hibernate flags them. |
| ERR-03 | Auth / Roles | `UserRole.java`, `database/schema.sql`, `frontend/login.html` | `PUBLIC_USER` role, public user dashboard, and `register.html` UI page are not implemented (only `ADMIN`, `OPERATOR`, `RESPONDER` exist). | **HIGH** | Clarify if `PUBLIC_USER` is needed for the demo; if yes, add safe migration + `register.html` + `public-dashboard.html`. |
| ERR-04 | Backend APIs | `DashboardController.java`, `frontend/pages/settings.html` | `GET /api/v1/system-logs` and `GET/PUT /api/v1/settings` are not implemented (UI shows unavailable notices). | **MEDIUM** | Add `SystemLogController` and `SystemSettingController` (ADMIN-only) if required for demonstration. |
| ERR-05 | Evidence | `EvidenceController.java`, `frontend/pages/evidence.html` | Only evidence metadata is supported; binary `multipart/form-data` file upload/download is not implemented. | **MEDIUM** | Add secure local-disk upload/download endpoints with size/MIME checks if required, or keep metadata-only. |
| ERR-06 | Security | `TokenRevocationService.java`, `LoginRateLimiter.java` | Revoked tokens and login rate limits are stored in memory (`ConcurrentHashMap`) and reset on backend restart. | **MEDIUM** | Acceptable for single-node college demo; document or move to MySQL/Redis for multi-instance production. |
| ERR-07 | Python AI | `ai-service/app/services/object_detection.py` | OpenCV `5.1.0` lacks `cv2.HOGDescriptor`, causing fallback to experimental contour-region detection. | **MEDIUM** | Keep clearly labelled as experimental, or load a verified-licence ONNX model in `models/`. |
| ERR-08 | Frontend UI | `incident-details.html`, `response-teams.html` | Backend `PUT /incidents/{id}`, `PUT /response-teams/{id}`, and `GET /response-teams/{id}/history` are not wired to UI edit modals. | **LOW** | Add edit/history UI controls in `incidents.js` and `response-teams.js`. |
| ERR-09 | Python Tests | `ai-service/tests/*.py` | `StarletteDeprecationWarning` regarding `httpx` vs `httpx2` in `TestClient`. | **LOW** | Informational warning only; all 13 tests pass. |

---

## 4. API Integration Mapping Summary

- **Auth:** `login.html` -> `POST /api/v1/auth/login`, `GET /api/v1/auth/me`, `POST /api/v1/auth/logout` (JWT in `sessionStorage`).
- **Dashboard & Analytics:** `dashboard.html`, `analytics.html`, `reports.html` -> `/api/v1/dashboard/*`, `/api/v1/analytics/*`, `/api/v1/reports/*`, `/api/v1/system/health`.
- **Operations:** `live-monitoring.html`, `ai-detections.html`, `incidents.html`, `incident-details.html`, `dispatch.html`, `response-teams.html`, `emergency-map.html`, `notifications.html`, `responder-dashboard.html` -> `/api/v1/cameras`, `/api/v1/ai/*`, `/api/v1/incidents/*`, `/api/v1/dispatch/*`, `/api/v1/response-teams/*`, `/api/v1/map/*`, `/api/v1/locations/*`, `/api/v1/notifications/*`, `/ws`.

---

## 5. Recommended Order for Fixing Everything

1. **Step 1 (CRITICAL):** Verify live MySQL connection (`DRISHTI_DB_USERNAME`, `DRISHTI_DB_PASSWORD`, `DRISHTI_JWT_SECRET`) and run `mvn spring-boot:run` to test `ddl-auto=validate` against `drishti_suraksha`.
2. **Step 2 (HIGH):** Fix any Hibernate entity/column mismatches discovered in Step 1 without dropping/modifying existing data.
3. **Step 3 (HIGH):** Decide whether `register.html` and `PUBLIC_USER` role/dashboard should be added.
4. **Step 4 (MEDIUM/LOW):** Optionally add `system-logs` / `settings` endpoints and edit modals for incidents/teams, then run a full live browser + AI + MySQL walkthrough.
