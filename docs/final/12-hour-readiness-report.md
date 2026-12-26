# DRISHTI SURAKSHA — 12-Hour Live Demo & Submission Readiness Report

**Inspection Date:** 2026-12-24  
**Mode:** Read-Only Verification (no source code, database, or package modifications performed).

---

## 1. Module-by-Module Readiness Matrix

| Module | Current Status | Exact Error / Gap Observed | File / Endpoint Involved | Fastest Safe Fix | Est. Time |
|---|---|---|---|---|---|
| **Backend Build & Unit Tests (`backend/`)** | **READY (Unit Level)** | `mvn test -q` exited with code `0` (28/28 unit tests pass). Live Spring Boot startup (`mvn spring-boot:run`) **not verified** without DB env vars. | `backend/pom.xml`, `backend/src/test/...` | Set `DRISHTI_DB_USERNAME`, `DRISHTI_DB_PASSWORD`, `DRISHTI_JWT_SECRET` in PowerShell before `mvn spring-boot:run`. | 5 min |
| **MySQL Database (`drishti_suraksha`)** | **PARTIALLY VERIFIED** | `MySQL80` service is `Running` and listening on port `3306`, but `DRISHTI_DB_PASSWORD` is unset in shell. Live `drishti_suraksha` schema compatibility and `002_emergency_contacts_and_calls.sql` application are **unverified**. | `database/migrations/002_emergency_contacts_and_calls.sql`, `application.properties` | Run `mysql -u root -p drishti_suraksha < database/migrations/002_emergency_contacts_and_calls.sql` and start backend with `ddl-auto=validate`. | 10 min |
| **Python AI Service (`ai-service/`)** | **READY (CPU Baseline)** | `pytest` passed (`16 passed`). `/health`, `/api/v1/ai/models/status`, `/api/v1/ai/camera/status` return `200`. **Gap:** `models/` has only `README.md` (`external_onnx_yolo` = `NOT_LOADED`); all 5 loaded detectors are experimental OpenCV heuristics (`is_experimental=True`). | `ai-service/models/`, `ai-service/app/services/knife_detection.py`, `smoke_fire_detection.py`, `accident_analysis.py` | Acceptable for college demo with `EXPERIMENTAL` disclaimers; optionally place a valid `yolov8n.onnx` in `ai-service/models/` for stronger object/knife detection. | 15–30 min |
| **Android Mobile Camera Integration** | **PARTIALLY VERIFIED** | `MobileCameraService` (`cv2.VideoCapture`) validates `http/https/rtsp` URLs and serves MJPEG `/api/v1/ai/camera/stream`, but **live Android IP Webcam stream has not been tested** against physical phone hardware. | `ai-service/app/services/mobile_camera_service.py`, `frontend/pages/live-monitoring.html` | Install IP Webcam on Android, connect phone + laptop to same Wi-Fi, test `http://<phone-ip>:8080/video` in Live Monitoring. | 15 min |
| **Frontend Responder Console** | **BROKEN ACTION** | `responder-dashboard.js:75` calls `PATCH /api/v1/dispatch/{id}/status`, which **does not exist** in `DispatchController.java` (causes HTTP 404/405 when responder clicks *Mark En Route / Arrived / Completed*). | `frontend/assets/js/responder-dashboard.js`, `backend/.../DispatchController.java` | Add `PATCH /api/v1/dispatch/{id}/status` to `DispatchController` / `DispatchService` (or align UI buttons to existing endpoints). | 20 min |
| **Frontend Overview & Settings** | **PARTIALLY WORKING** | `dashboard.html` System Activity card shows static text (`GET /api/v1/system-logs` not exposed); `settings.html` is a static placeholder; `system-health.js` is unused. | `frontend/dashboard.html`, `frontend/pages/settings.html`, `frontend/assets/js/system-health.js` | Wire `dashboard.html` System Activity to `/notifications` + `/calls` and add live health check to `settings.html`. | 30 min |
| **Frontend–Backend–AI Integration** | **CONFIGURED / UNVERIFIED LIVE** | All REST URLs in `frontend/assets/js/*.js` match Spring Boot controllers except `responder-dashboard.js`. End-to-end runtime flow **unverified** while backend/DB are stopped. | `frontend/assets/js/api.js`, `monitoring.js`, `incidents.js`, `emergency-contacts.js` | Boot all 3 services (`uvicorn`, `mvn spring-boot:run`, `http.server`) and run a full smoke test from login to simulated call. | 30 min |
| **Security & Auth** | **READY (Code Level)** | 0 hardcoded passwords/API keys found in config/JS/Python. Stateless JWT + BCrypt + RBAC configured in `SecurityConfig.java`. | `SecurityConfig.java`, `api.js`, `application.properties` | Ensure `DRISHTI_JWT_SECRET` (>= 32 chars) and `DRISHTI_DB_PASSWORD` are set via env vars; keep `drishti.calling.mode=TEST_MODE` for demo unless Twilio is configured. | 5 min |

---

## 2. Top Five Immediate Fixes (Prioritized for 12-Hour Demo)

1. **[CRITICAL — ~10 min] Apply MySQL Migration & Verify Live Backend Startup:**  
   Run `database/migrations/002_emergency_contacts_and_calls.sql` against `drishti_suraksha` and start `mvn spring-boot:run` with `DRISHTI_DB_USERNAME`, `DRISHTI_DB_PASSWORD`, and `DRISHTI_JWT_SECRET` to confirm Hibernate `ddl-auto=validate` passes on all tables.
2. **[CRITICAL — ~20 min] Fix Responder Dispatch Status Endpoint Mismatch:**  
   `responder-dashboard.js` calls `PATCH /api/v1/dispatch/{id}/status`, which is missing in `DispatchController.java`. Implement the endpoint in `DispatchController` / `DispatchService` so responder progress updates work during the demo.
3. **[HIGH — ~15 min] Test Live Android IP Webcam Stream End-to-End:**  
   Start FastAPI (`uvicorn app.main:app --host 0.0.0.0 --port 8000`), connect an Android phone running IP Webcam on the same Wi-Fi, and verify `/api/v1/ai/camera/connect`, `/stream`, and detection submission to Java.
4. **[HIGH — ~30 min] Replace Static Placeholders on `dashboard.html` & `settings.html`:**  
   Show live `/notifications` + `/calls` in `dashboard.html`'s System Activity panel, add a Service Health strip, and wire `settings.html` to `/system/health` & `/ai/health`.
5. **[MEDIUM — ~15 min] Add Mobile Sidebar Backdrop & Optional ONNX Model:**  
   Add tap-outside-to-close backdrop for `.ds-sidebar.mobile-open` on `< 992px` viewports, and optionally place `yolov8n.onnx` in `ai-service/models/` if higher detection accuracy is desired over the OpenCV experimental baselines.
