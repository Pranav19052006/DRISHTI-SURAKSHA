# College Project Demonstration Guide — DRISHTI SURAKSHA

1. **Introduction & Architecture:** Present the 3-tier flow (`Frontend -> Java Spring Boot -> MySQL` + `Python FastAPI AI Service` over REST).
2. **Start All Services:** Follow the 4-terminal PowerShell commands in `README.md`.
3. **Login (`http://localhost:5500/login.html`):** Sign in as `operator.demo@drishtisuraksha.local` (`Operator@123`).
4. **Dashboard & Cameras:** Show `dashboard.html` KPIs/charts and `pages/live-monitoring.html` demo cameras.
5. **AI Detection (`pages/ai-detections.html`):** Upload a sample `.jpg` with `CAM-DEMO-001`, show Java forwarding to Python, and note `incident_verified: false`.
6. **Human Verification (`pages/incidents.html` -> `incident-details.html`):** Review AI score, timeline, and click **Verify Incident**.
7. **Simulated Dispatch (`pages/dispatch.html`):** Show `"SIMULATED DISPATCH — DEMONSTRATION ONLY"`, team recommendation, and assign an `AVAILABLE` unit.
8. **Responder Workflow (`pages/responder-dashboard.html`):** Sign in as `responder.demo@drishtisuraksha.local` (`Responder@123`), mark **En Route** -> **Arrived** -> **Completed** with notes.
9. **Map, Analytics & Reports:** Open `pages/emergency-map.html` (click **Simulate Team Move**), `pages/analytics.html`, and export a PDF/CSV report from `pages/reports.html`.
10. **Conclude with Limitations:** Clearly state experimental CV baselines and simulated-only dispatch.
