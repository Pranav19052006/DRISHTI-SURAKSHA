# Testing Report — DRISHTI SURAKSHA

## 1. Automated Tests Executed (PASSED)
- **Java Backend (`mvn test`):** **24 PASSED, 0 FAILED, 0 ERRORS** (`142` main source files compiled):
  - `JwtAndSecurityUnitTest`: 5/5 PASSED (JWT signing/parsing, malformed token rejection, revocation, BCrypt, LoginRateLimiter).
  - `AiIntegrationUnitTest`: 5/5 PASSED (AI health cooldown, `PENDING_VERIFICATION` creation, duplicate grouping, invalid confidence rejection, path-traversal/extension check).
  - `IncidentWorkflowUnitTest`: 5/5 PASSED (transition guards, verification + severity audit history, team matching, unverified/offline/duplicate dispatch rejection, responder ownership).
  - `MapAndNotificationUnitTest`: 4/4 PASSED (false-alarm filtering, simulated movement + WS event, notification RBAC, WebSocket JWT `CONNECT` guard).
  - `AnalyticsAndReportUnitTest`: 5/5 PASSED (false-alarm rate + zero denominator, verification/response durations, confusion matrix, invalid date range, CSV escaping + OpenPDF `%PDF-` bytes).
- **Python AI Service (`.\venv\Scripts\pytest.exe -v`):** **13 PASSED, 0 FAILED** (`test_health.py`, `test_validation.py`, `test_detection.py`).
- **Frontend HTTP Serving:** **18/18 HTML pages** returned HTTP `200` over `python -m http.server 5500`.

## 2. Live MySQL & Browser End-to-End Tests (BLOCKED)
- Live execution of `database/schema.sql`, `sample_data.sql`, and browser-to-MySQL end-to-end flows are **BLOCKED** in this session because `MySQL80` `root@localhost` requires the user's MySQL password (`DRISHTI_DB_PASSWORD` not provided).
