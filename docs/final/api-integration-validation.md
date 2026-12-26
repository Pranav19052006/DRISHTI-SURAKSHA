# API Integration Validation — DRISHTI SURAKSHA

- **Frontend <-> Java Backend:** Centralized in `frontend/assets/js/api.js` using `APP_CONFIG.API_BASE_URL` and `sessionStorage` JWT Bearer tokens.
- **Java Backend <-> Python AI Service:** `PythonAiClient` (`RestClient`) forwards multipart images/videos to `http://127.0.0.1:8000/api/v1/ai/detect/*` with configurable timeouts and optional `X-AI-Service-Key`.
- **WebSocket:** `emergency-map.js` connects to `APP_CONFIG.WS_URL` (`/ws`) via STOMP with JWT `Authorization` header on `CONNECT`.
- **Status:** Automated contract/unit tests **PASSED**; live end-to-end HTTP tests against MySQL **BLOCKED** pending user-supplied `DRISHTI_DB_PASSWORD`.
