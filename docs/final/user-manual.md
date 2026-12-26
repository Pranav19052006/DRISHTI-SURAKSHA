# User Manual — DRISHTI SURAKSHA

## 1. Signing In
Open `http://localhost:5500/login.html`. Depending on your role, you are redirected to:
- **ADMIN / OPERATOR:** `dashboard.html` (Command Centre Overview).
- **RESPONDER:** `pages/responder-dashboard.html` (Mobile-first Responder Console).

## 2. Operator & Admin Workflows
1. **Live Monitoring (`pages/live-monitoring.html`):** View registered cameras (`ONLINE`/`OFFLINE`/`MAINTENANCE`) and recent AI observations.
2. **AI Detection Logs (`pages/ai-detections.html`):** Upload a sample `.jpg`/`.png` or `.mp4`/`.avi` to run Python CV analysis via Java and review saved detections.
3. **Incident Management (`pages/incidents.html` & `incident-details.html`):** Filter incidents, inspect AI observations/evidence/timeline, override severity, **Verify Incident**, **Mark False Alarm**, or **Mark Resolved**.
4. **Simulated Dispatch (`pages/dispatch.html`):** Select a `VERIFIED` incident, view the recommended unit type, and assign an `AVAILABLE` simulated team.
5. **Emergency Map (`pages/emergency-map.html`):** Toggle camera, incident, and simulated team layers; use **Simulate Team Move** in Demonstration Mode.
6. **Analytics & Reports (`pages/analytics.html` & `reports.html`):** Filter trends, inspect rule-based insights, run confusion-matrix evaluations, and export CSV/PDF reports.
