# Final Project Summary — DRISHTI SURAKSHA

**DRISHTI SURAKSHA** (*Detect • Alert • Respond • Save Lives.*) is a 3-tier public safety and emergency response demonstration platform built across 11 parts:

1. **Frontend:** 18 responsive HTML5/Bootstrap 5 pages + 4 CSS files + 18 ES6 JS modules (`Chart.js`, `Leaflet.js`, STOMP WebSocket).
2. **Java Backend:** Java 21 + Spring Boot 3.4.3 (`142` source files) with stateless JWT auth, RBAC (`ADMIN`, `OPERATOR`, `RESPONDER`), login rate limiting, incident lifecycle, verification, team matching, simulated dispatch, map/location/notification APIs, STOMP WebSocket, analytics, and PDF/CSV reporting.
3. **Database:** MySQL 8 (`drishti_suraksha`, 12 normalized InnoDB tables in `database/schema.sql`).
4. **Python AI Service:** FastAPI + OpenCV 5.1.0 microservice (`13` passing pytest tests) communicating with Java strictly via REST.
