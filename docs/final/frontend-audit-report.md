# Frontend Audit Report — DRISHTI SURAKSHA

**Audit Date:** 2026-12-24  
**Scope:** Read-only inspection and verification of `frontend/` (HTML5, CSS3, ES6+ JavaScript modules, CDN dependencies, and API contract alignment with `backend/` and `ai-service/`).  
**Rule Compliance:** No source code modified, no files deleted/renamed, no packages installed.

---

## 1. Overall Frontend Status

- **Architecture:** Pure **HTML5 + CSS3 + Vanilla ES6+ JavaScript** (no build step or React/Angular). Uses Bootstrap 5.3.3, Bootstrap Icons 1.11.3, Chart.js 4.4.4, Leaflet 1.9.4, and `@stomp/stompjs` 7.0.0 via CDN.
- **Static Serving Check:** HTTP `200` verified for `index.html`, `login.html`, `dashboard.html`, `pages/live-monitoring.html`, `pages/incident-details.html`, and `pages/emergency-contacts.html`.
- **JavaScript Syntax Check (`node --check`):** **PASSED** (0 syntax errors across all 22 JS files in `frontend/assets/js/`).
- **Local Link & DOM ID Check:** **PASSED** (0 broken local `href`/`src` links; 0 missing `document.getElementById(...)` targets).
- **Classification by Area:**
  - **Working (Static/Syntax/Wiring verified):** `index.html`, `login.html`, `dashboard.html` (KPI/charts/recent incidents), `incidents.html`, `incident-details.html`, `dispatch.html`, `response-teams.html`, `ai-detections.html`, `analytics.html`, `reports.html`, `cameras.html`, `users.html`, `notifications.html`, `evidence.html`, `emergency-contacts.html`, `live-monitoring.html`.
  - **Partially Working:**
    - `pages/responder-dashboard.html` + `responder-dashboard.js`: Loads `/dispatch/my`, **but** status update buttons (`Mark En Route`, `Mark Arrived`, `Mark Completed`) call `PATCH /api/v1/dispatch/{id}/status`, which **does not exist** in `DispatchController.java`.
    - `dashboard.html`: Displays a static notice in the **System Activity** panel (`GET /api/v1/system-logs` not exposed) instead of showing available call/notification activity.
    - `pages/live-monitoring.html`: Mobile camera stream URL (`AI_STREAM_BASE` defaults to `http://127.0.0.1:8000`) works locally, but live camera/AI integration cannot be verified without the backend, MySQL, and a physical Android phone stream.
  - **Not Implemented:**
    - `pages/settings.html` + `settings.js`: Intentional placeholder because `system_settings` REST endpoints are not exposed on the backend.
    - Public user registration page/form (only `login.html` exists; `/auth/register` has no frontend page).
  - **Cannot Verify Without Backend / Database:** End-to-end JWT login, live MySQL-backed tables/charts, STOMP WebSocket real-time map updates, and live Twilio/TEST_MODE calls.

---

## 2. File-by-File Findings

### Root HTML & Config
- `index.html`: **Working.** Landing page using `assets/css/styles.css` (note: separate from `style.css` used by all dashboard pages). Links to `login.html` via "Explore Dashboard".
- `login.html`: **Working.** Email/password form, password visibility toggle, inline spinner, error alert, JWT session redirect via `auth.js`.
- `dashboard.html` + `dashboard.js`: **Partially Working.** Loads `/dashboard/summary`, `/dashboard/incidents-by-severity`, `/dashboard/incidents-by-type`, `/dashboard/recent-incidents`. Right-hand **System Activity** card is a static notice (`GET /api/v1/system-logs` not exposed). Missing live service health strip and AI detection track summary.
- `vercel.json`: **Working.** Sets `X-Content-Type-Options: nosniff` and `X-Frame-Options: DENY`.

### CSS (`frontend/assets/css/`)
- `style.css` (2124 B) & `styles.css` (2831 B): **CSS Duplication.** `index.html` loads `styles.css`, while `login.html`, `dashboard.html`, and all `pages/*.html` load `style.css`.
- `dashboard.css` (2830 B), `components.css` (2337 B), `responsive.css` (849 B): **Partially Working.** Core layout and badges are clean, but on `< 992px` screens `.ds-sidebar.mobile-open` has no backdrop overlay or tap-outside-to-close handler.

### Core JS (`frontend/assets/js/`)
- `config.js`: **Working.** Defines `APP_CONFIG.API_BASE_URL` (`http://localhost:8080/api/v1` on localhost/file), `WS_URL`, `createEl()` (XSS-safe `textContent`), `formatUtcDate()`, and `statusBadgeClass()`.
- `api.js`: **Working.** Centralized `fetch` wrapper with JWT bearer header, `401` session clear + redirect to `login.html`, and `upload()` helper.
- `auth.js`: **Working.** `login()`, `logout()`, `redirectByRole()`, and `requireAuth(allowedRoles)` verifying `/auth/me`.
- `navigation.js`: **Working.** Role-filtered sidebar (`ADMIN`, `OPERATOR`, `RESPONDER`), search input hook, and mobile toggle. `Emergency Contacts` is currently restricted to `ADMIN` only.
- `main.js`: **Working (Legacy Part 1 stub).** References `#exploreDashboardBtn`, which is no longer present in `index.html` (safe no-op because of `if (exploreBtn)` guard).

### Feature Pages (`frontend/pages/` & `frontend/assets/js/`)
- `live-monitoring.html` + `monitoring.js`: **Partially Working.** Connects to `/ai/camera/connect`, `/disconnect`, `/monitoring/start`, `/monitoring/stop`, `/status`, and Python MJPEG `/api/v1/ai/camera/stream`. Lacks loading spinners on camera connect/AI start buttons and explicit category badges for Knife/Fire/Experimental Accident detections.
- `incidents.html`, `incident-details.html` + `incidents.js`: **Working (code-verified).** Incident list, filters, verification (`verify`, `request-review`, `mark-false-alarm`), severity update, resolve, and **Emergency Contact & Outgoing Call** controls (`/calls/incident/{id}`).
- `emergency-contacts.html` + `emergency-contacts.js`: **Working (code-verified).** Lists/updates `POLICE`, `AMBULANCE`, `FIRE_SERVICE` contacts, shows provider status, triggers test calls, and displays call/contact history. Currently `ADMIN`-only.
- `dispatch.html` + `dispatch.js`: **Working (code-verified).** Creates dispatches and calls `/dispatch/{id}/approve`, `/assign/{teamId}`, and `/cancel`.
- `responder-dashboard.html` + `responder-dashboard.js`: **Broken Action Buttons.** `updateProgress()` calls `PATCH /api/v1/dispatch/{id}/status`, which **does not exist** in `DispatchController.java` (returns 404/405).
- `emergency-map.html` + `emergency-map.js`: **Cannot Verify Live Runtime.** Uses Leaflet + OpenStreetMap + STOMP WebSocket (`/ws`). Requires running backend for `/map/*` and `/locations/simulate`.
- `ai-detections.html` + `ai-detections.js`: **Working (code-verified).** Media upload (`/ai/analyze/image`, `/ai/analyze/video`), health badge, and detection table. Missing quick-filter pills for `KNIFE_LIKE_OBJECT`, `FIRE`/`SMOKE`, and `POSSIBLE_ACCIDENT_INDICATOR`.
- `analytics.html` + `analytics.js`: **Working (code-verified).** Wired to `/analytics/*` endpoints and Chart.js.
- `reports.html` + `reports.js`: **Working (code-verified).** Downloads CSV/PDF from `/reports/export`.
- `cameras.html` + `cameras.js`, `response-teams.html` + `response-teams.js`, `users.html` + `users.js`, `evidence.html` + `evidence.js`, `notifications.html` + `notifications.js`: **Working (code-verified).** All endpoints match `CameraController`, `ResponseTeamController`, `UserController`, `EvidenceController`, and `NotificationController`.
- `settings.html` + `settings.js`: **Not Implemented.** Static notice only (backend `system_settings` endpoints not exposed).
- `system-health.js`: **Orphaned/Unused JS Module.** Calls `GET /system/health`, but no HTML page currently imports `system-health.js`.

---

## 3. Critical Errors, Broken Links & API Problems

| Category | Finding |
|---|---|
| **Critical API Mismatch** | `responder-dashboard.js:75` calls `PATCH /dispatch/${dispatchId}/status`, which does **not** exist in `DispatchController.java` (`approve`, `assign`, `cancel` exist, but not `/status`). |
| **Broken Local Links** | None (0 broken `href`/`src` links across all 17 HTML files). |
| **Missing Assets / DOM IDs** | None (0 missing `getElementById` targets; `main.js` safely guards missing `#exploreDashboardBtn`). |
| **JavaScript Syntax Errors** | None (`node --check` passed on all 22 JS files). |
| **Unused / Placeholder Modules** | `system-health.js` is not imported by any HTML page; `settings.html` has no functional controls; `dashboard.html` System Activity card is static. |
| **Hardcoded Localhost AI Stream** | `monitoring.js:14` defaults `AI_STREAM_BASE` to `http://127.0.0.1:8000` (works locally; requires `window.__DRISHTI_AI_URL__` override if deployed remotely). |

---

## 4. Security Concerns

1. **JWT Storage in `sessionStorage` (`api.js`):** Safer than `localStorage` across tabs/restarts, and `createEl()` uses `textContent` to prevent DOM XSS. However, any third-party CDN script compromise (e.g., missing SRI `integrity` attributes on Chart.js, Leaflet, STOMP, and Bootstrap Icons CDNs — only `index.html` Bootstrap CSS has `integrity`) could read `sessionStorage`.
2. **Client-Side Role Guards Only Complement Backend RBAC:** `requireAuth(["ADMIN"])` in JS redirects unauthorized users in the UI, which relies on Spring Security `SecurityConfig.java` enforcing actual API authorization.
3. **MJPEG Stream Direct Access:** `monitoring.js` loads `http://127.0.0.1:8000/api/v1/ai/camera/stream` directly in an `<img>` tag without a JWT header (relies on local network isolation).

---

## 5. Mobile Responsiveness Problems

1. **No Sidebar Backdrop / Outside-Tap Dismiss (`responsive.css`, `navigation.js`):** On `< 992px` viewports, tapping the hamburger menu opens `.ds-sidebar.mobile-open`, but there is no backdrop overlay to close it when tapping outside.
2. **Dense Action Tables on Small Screens:** `incidents.html`, `dispatch.html`, and `emergency-contacts.html` use `.table-responsive`, which works horizontally, but button groups in table cells can wrap awkwardly on `< 576px` screens.

---

## 6. Prioritized Fixes

### Critical
1. **Fix Responder Dispatch Progress Endpoint (`responder-dashboard.js` vs `DispatchController.java`):** Either align `responder-dashboard.js` with a valid backend dispatch status transition endpoint (requires backend approval if adding `/status`) or surface a clear UI notice until the endpoint is added.

### High
2. **Upgrade `dashboard.html` & `dashboard.js`:** Replace the static System Activity placeholder with real `/notifications` + `/calls` feeds, add a live Service Health strip (using `system-health.js` / `/system/health` and `/ai/health`), and add AI detection track counters (Fire/Smoke, Knife-Like Objects, Experimental Accident).
3. **Add Loading Spinners & Retry Buttons:** Add button loading states in `monitoring.js` (Connect Camera / Start AI) and retry buttons in error banners across `dashboard.js`, `monitoring.js`, `incidents.js`, and `emergency-map.js`.

### Medium
4. **Add Mobile Sidebar Backdrop (`responsive.css`, `navigation.js`):** Close `.ds-sidebar.mobile-open` when tapping outside on mobile/tablet.
5. **Enhance `ai-detections.html` & `emergency-contacts.html`:** Add one-click category filter pills (`FIRE`/`SMOKE`, `KNIFE_LIKE_OBJECT`, `POSSIBLE_ACCIDENT_INDICATOR`) with `EXPERIMENTAL` badges, and allow `OPERATOR` read-only access to Emergency Contacts & Call History.
6. **Enhance `settings.html`:** Display active frontend API/AI/WS URLs and live connectivity test buttons.

### Low
7. **Consolidate `styles.css` & `style.css` / Add CDN SRI Hashes:** Unify shared CSS tokens and add Subresource Integrity (`integrity`) attributes to CDN `<script>`/`<link>` tags.
