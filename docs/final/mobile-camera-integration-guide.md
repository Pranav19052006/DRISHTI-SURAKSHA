# Mobile Camera Integration Guide — DRISHTI SURAKSHA

## Overview
DRISHTI SURAKSHA supports live video ingestion from an Android smartphone camera over a local Wi-Fi network using OpenCV (`cv2.VideoCapture`) in the Python AI Detection Service (`ai-service/`) and proxied control endpoints in the Java Spring Boot backend (`backend/`).

## Architecture Flow
```text
Android Phone (IP Webcam App)
        ↓  (HTTP MJPEG / RTSP over Local Wi-Fi)
Python AI Service (http://127.0.0.1:8000)
  ├── MobileCameraService (cv2.VideoCapture + FrameConfirmationBuffer)
  ├── MJPEG Output Stream (/api/v1/ai/camera/stream)
  └── Detection Submission -> Java Backend (/api/v1/ai/detections/submit)
        ↓
Java Spring Boot Backend (http://localhost:8080)
  └── Proxies camera controls (/api/v1/ai/camera/*) for ADMIN & OPERATOR
        ↓
Frontend Live Monitoring Page (pages/live-monitoring.html)
```

## Setup Steps (Android + Laptop on Same Wi-Fi)
1. Install **IP Webcam** (or an equivalent RTSP/HTTP MJPEG camera app) on the Android phone.
2. Connect both the Android phone and the laptop to the **same local Wi-Fi network** (or mobile hotspot).
3. Open IP Webcam on the phone, scroll down, and tap **Start server**.
4. Note the IPv4 URL displayed on the phone screen, typically:
   - `http://<phone-ip>:8080/video` (MJPEG video stream)
5. In the DRISHTI SURAKSHA web UI, open **Live Monitoring** (`pages/live-monitoring.html`):
   - Enter the stream URL in **Mobile Camera Stream URL**.
   - Select the target registered **Camera ID** (default `1`).
   - Click **Connect Camera** -> status badge changes to `CAMERA CONNECTED` and the live MJPEG feed appears.
   - Click **Start AI Monitoring** -> status badge changes to `AI MONITORING ACTIVE`.

## Security & Network Notes
- Camera control endpoints in Java (`/api/v1/ai/camera/**`) are restricted to `ADMIN` and `OPERATOR` roles via Spring Security JWT.
- Only `http://`, `https://`, and `rtsp://` stream URLs are accepted; invalid schemes return HTTP `400`.
- Do not expose the Android IP Webcam port to the public internet; keep it on the local demonstration LAN.
