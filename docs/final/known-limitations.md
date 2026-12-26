# Known Limitations — DRISHTI SURAKSHA

1. **Experimental CV Baselines:** Smoke/fire, fall posture, accident indicator, and crowd density modules use OpenCV CPU heuristics without labelled dataset precision/recall benchmarking.
2. **No Continuous RTSP Streaming:** Live Monitoring displays `"Live video unavailable — demo camera."` for non-HTTP demo URLs; AI analyzes uploaded images and sampled video clips on demand.
3. **Simulated Dispatch & Coordinates:** Response teams, coordinates (`SIMULATED_DEMONSTRATION`), and dispatches are academic simulations only; no real emergency services are contacted.
4. **Pending Secondary Backend Endpoints:** `GET /api/v1/system-logs`, `GET/PUT /api/v1/settings`, and binary `multipart/form-data` evidence file storage are not yet implemented (frontend displays honest unavailable/metadata-only states).
5. **In-Memory Stores:** `TokenRevocationService` and `LoginRateLimiter` use in-memory maps suitable for single-instance deployment (Redis recommended for multi-instance production).
6. **Email Delivery:** `EmailNotificationService` is disabled by default (`drishti.notifications.email.enabled=false`) until SMTP credentials are configured.
