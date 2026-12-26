# Frontend Documentation — DRISHTI SURAKSHA

## 1. Architecture & Technology Stack

The frontend is a modular, vanilla **HTML5 + CSS3 + ES6+ JavaScript** web application styled with **Bootstrap 5**, **Bootstrap Icons**, **Chart.js**, and **Leaflet.js**.

- **API Client (`assets/js/api.js`):** Centralized `fetch` wrapper with JWT Bearer injection (`sessionStorage`), HTTP status handling (`400`, `401`, `403`, `404`, `409`, `500`), and network failure handling.
- **Configuration (`assets/js/config.js`):** Stores `API_BASE_URL` (`http://localhost:8080/api/v1`) and XSS-safe DOM helper functions.
- **Authentication (`assets/js/auth.js`):** Connects to `/api/v1/auth/login`, `/auth/me`, and `/auth/logout`, and enforces role-based page redirects (`ADMIN`/`OPERATOR` -> `dashboard.html`, `RESPONDER` -> `pages/responder-dashboard.html`).
- **Navigation (`assets/js/navigation.js`):** Renders the collapsible sidebar and topbar dynamically based on the authenticated user's role.

---

## 2. How to Start the Frontend (Windows PowerShell)

```powershell
cd c:\Users\prana\OneDrive\Desktop\pbl\DRISHTI-SURAKSHA\frontend
python -m http.server 5500
```

Open `http://localhost:5500/index.html` or `http://localhost:5500/login.html` in your browser.

---

## 3. Role-Specific Pages

- **Public:** `index.html`, `login.html`
- **ADMIN & OPERATOR:** `dashboard.html`, `pages/live-monitoring.html`, `pages/incidents.html`, `pages/incident-details.html`, `pages/emergency-map.html`, `pages/dispatch.html`, `pages/response-teams.html`, `pages/ai-detections.html`, `pages/evidence.html`, `pages/analytics.html`, `pages/cameras.html` (read-only for Operator)
- **ADMIN Only:** `pages/users.html`, `pages/settings.html`
- **RESPONDER Only:** `pages/responder-dashboard.html`

---

## 4. Troubleshooting

- **Network Error / Backend Unreachable:** Confirm Spring Boot is running on `http://localhost:8080` and `drishti.cors.allowed-origins` includes `http://localhost:5500`.
- **401 Unauthorized:** Your 15-minute JWT token expired or was revoked; sign in again at `login.html`.
