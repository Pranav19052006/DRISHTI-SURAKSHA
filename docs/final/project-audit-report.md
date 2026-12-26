# Project Audit Report — DRISHTI SURAKSHA

## 1. Repository Structure Audited
- `frontend/`: 18 HTML pages (`index.html`, `login.html`, `dashboard.html`, 15 `pages/*.html`), 4 modular CSS files, 18 ES6 JS modules, `vercel.json`.
- `backend/`: Java 21 Spring Boot 3.4.3 Maven project (`142` Java source files, 12 JPA entities, 12 repositories, 14+ services, 14+ controllers, 5 unit test suites).
- `ai-service/`: Python 3.11.9 FastAPI + OpenCV 5.1.0 microservice (`13` pytest tests).
- `database/`: `schema.sql` (12 tables), `sample_data.sql`, `README.md`, `backup-restore-guide.md`.
- `docs/`: Architecture, API, security, AI, incidents, maps, notifications, analytics, and final reports.

## 2. Module Status
- **Working & Automated-Test Verified:** Auth/JWT, RBAC, LoginRateLimiter, Incident Lifecycle, Verification, Team Matching, Simulated Dispatch, Map/Location/Notification/WebSocket, Analytics/Insights/PDF+CSV Export, Python AI CV baselines.
- **Incomplete / Pending Backend Endpoints:** `GET /api/v1/system-logs` (for dashboard System Activity panel), `GET/PUT /api/v1/settings` (for `settings.html`), binary `multipart/form-data` evidence file upload (currently metadata-only).
- **Bugs Identified & Fixed in Part 11:**
  1. Removed stray PowerShell text (`cd backend\n.\mvnw.cmd spring-boot:run`) from lines 1–2 of `backend/pom.xml`.
  2. Added `LoginRateLimiter` (`429 Too Many Requests` after 5 failed attempts in 60s).
  3. Replaced hardcoded `localhost:8080` in `config.js` and `emergency-map.js` with environment-aware URL resolution.
