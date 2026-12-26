# Location Tracking & Demonstration Mode — DRISHTI SURAKSHA

- **Location Sources:**
  - `CAMERA_REGISTERED_LOCATION` (`APPROXIMATE` / `VERIFIED`) for cameras and camera-derived incidents.
  - `DEMONSTRATION_DATA` (`SIMULATED`) for demonstration response team coordinates.
  - `UNKNOWN` when coordinates are absent (displayed as `"Location unavailable"`).
- **Simulated Team Movement:** `POST /api/v1/locations/simulate` and `PUT /api/v1/locations/response-teams/{id}` validate latitude `[-90, 90]` and longitude `[-180, 180]`, update `response_teams`, and broadcast `TEAM_LOCATION_UPDATED` over WebSocket.
- **Privacy & Safety:** No real GPS hardware is claimed; no real emergency facility coordinates are invented.
