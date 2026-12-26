# DRISHTI SURAKSHA — Project & PBL Demo Guide

**DRISHTI SURAKSHA** is an AI-Powered Integrated Public Safety & Emergency Response System with real-time camera monitoring (laptop webcam & Android IP Webcam), automated AI threat alerts (fire/smoke & knife-like objects), human-verified incident management, and Google Maps integration.

---

## 1. Architecture & Ports

| Service | Tech Stack | Port / URL |
| :--- | :--- | :--- |
| **Frontend** | HTML, CSS, JavaScript, Bootstrap 5, Chart.js, Google Maps JS API | `http://localhost:5500` |
| **Backend API** | Java, Spring Boot 3.4.3, Spring Security, Spring Data JPA | `http://localhost:8080` |
| **AI Service** | Python, FastAPI, OpenCV, NumPy, Ultralytics YOLOv8 | `http://localhost:8000` |
| **Database** | MySQL 8 (`drishti_suraksha`) | `localhost:3306` |

---

## 2. How to Start All Services (PowerShell)

Open **3 separate PowerShell terminals** and run one command in each:

### Terminal 1 — Python AI Service (Port `8000`)
```powershell
cd C:\Users\prana\OneDrive\Desktop\pbl\DRISHTI-SURAKSHA\ai-service
.\venv\Scripts\uvicorn.exe app.main:app --host 0.0.0.0 --port 8000
```

### Terminal 2 — Java Spring Boot Backend (Port `8080`)
```powershell
cd C:\Users\prana\OneDrive\Desktop\pbl\DRISHTI-SURAKSHA\backend
.\start-backend.ps1
```

### Terminal 3 — Frontend HTTP Server (Port `5500`)
```powershell
cd C:\Users\prana\OneDrive\Desktop\pbl\DRISHTI-SURAKSHA\frontend
python -m http.server 5500
```

Then open in Chrome/Edge:
- **Home / Login:** `http://localhost:5500/index.html`
- **Live Monitoring:** `http://localhost:5500/pages/live-monitoring.html`
- **Dashboard:** `http://localhost:5500/dashboard.html`

> **Tip:** After any frontend edit, press `Ctrl + F5` in the browser to clear cached CSS/JS.

---

## 3. Live Camera & AI Detection Workflow

Both the **Laptop Webcam (`webcam://0`)** and **Android Mobile Camera (`http://<phone-ip>:8080/video`)** use the same AI pipeline in `ai-service/app/services/mobile_camera_service.py`:

- **Detections supported:**
  - **Fire & Smoke** (`smoke_fire_service`)
  - **Knife-like Object** (`knife_service`)
- **Visual bounding boxes:**
  - **Red square/rectangle + confidence `%`** when a threat is detected (`ALERT: FIRE` / `ALERT: KNIFE_LIKE_OBJECT`).
  - **Green border (`SAFE: NO THREAT DETECTED`)** when no threat is detected.
- **False-positive protection:** Requires confirmation across **3 out of 5 frames** (`FrameConfirmationBuffer`) before raising an alert.

### How to Connect Laptop Webcam
1. Open `http://localhost:5500/pages/live-monitoring.html`.
2. Click **`Turn On Camera (Webcam)`** (green button).
3. Click **`Start AI Monitoring`**.
4. Click **`Turn Off Camera`** (red button) anytime to release the webcam.

### How to Connect Android Mobile Camera
1. Connect both your **Android phone** and **laptop** to the **same Wi-Fi network** (or phone hotspot).
2. Open the **IP Webcam** app on Android and tap **Start server**.
3. Note the URL shown on the phone (e.g. `http://192.168.x.x:8080`) and append `/video`:
   ```text
   http://<phone-ip>:8080/video
   ```
4. Paste it into **Mobile Camera Stream URL** on `live-monitoring.html`, then click **`Connect URL`** → **`Start AI Monitoring`**.

---

## 4. Alerts, Notifications & Emergency Calling

- **Dashboard & Browser Notifications (Automatic):**
  - Confirmed AI detections display an `ALERT: ... — Awaiting Human Verification` banner on the Live Monitoring page, log an incident + alert in MySQL via `AiDetectionProcessingService`, and trigger a Windows/Browser pop-up notification (once **`Enable Browser Alerts`** is allowed).
- **Emergency Calls (`TelephonyCallService`):**
  - **Human verification is mandatory:** AI detections never trigger automatic real phone calls or dispatch.
  - Operators must verify the incident first before initiating a call via `/api/v1/calls`.
  - By default, calling runs in **`TEST_MODE`** (`SIMULATED_SUCCESS`) unless Twilio credentials and `drishti.calling.enabled=true` are configured.

---

## 5. Security & API Key Configuration

- Google Maps API keys are stored locally in **gitignored** files so secrets are never pushed to GitHub:
  - Frontend: `frontend/assets/js/local-config.js`
  - Backend: `backend/.env.local`
