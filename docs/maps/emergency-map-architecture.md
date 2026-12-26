# Emergency Map Architecture — DRISHTI SURAKSHA

- **Frontend:** Leaflet.js + OpenStreetMap tiles (`pages/emergency-map.html`, `assets/js/emergency-map.js`).
- **Map Layers:**
  - Cameras (`GET /api/v1/map/cameras`) — Emerald markers with demo camera status.
  - Incidents (`GET /api/v1/map/incidents`) — Severity-coded markers (`LOW` Green, `MEDIUM` Yellow, `HIGH` Orange, `CRITICAL` Red); `FALSE_ALARM` hidden by default.
  - Simulated Response Teams (`GET /api/v1/map/response-teams`) — Blue markers tagged `SIMULATED_DEMONSTRATION`.
- **Real-Time Updates:** STOMP over WebSocket (`/ws`, `/topic/map-updates`) with JWT authentication on `CONNECT` and automatic reconnect + REST fallback.
