# DRISHTI SURAKSHA — Backend API Testing Guide (Part 3)

Base URL: `http://localhost:8080/api/v1`

---

## Prerequisites (Windows PowerShell)

Set your MySQL credentials in PowerShell before starting the backend:
```powershell
$env:DRISHTI_DB_USERNAME = "root"
$env:DRISHTI_DB_PASSWORD = "YOUR_MYSQL_PASSWORD"
cd c:\Users\prana\OneDrive\Desktop\pbl\DRISHTI-SURAKSHA\backend
mvn spring-boot:run
```

---

## 1. Health Check

* **Endpoint:** `GET /api/v1/health`
* **Expected Response (`200 OK`):**
  ```json
  {
    "success": true,
    "message": "Application and database are healthy",
    "data": {
      "application": "drishti-suraksha-backend",
      "status": "UP",
      "database": "CONNECTED"
    },
    "timestamp": "2026-12-24T12:00:00Z"
  }
  ```
* **Error Case (`503 Service Unavailable`):** Returned when MySQL is stopped or unreachable, without exposing credentials or SQL stack traces.

---

## 2. Users

* **Create User:** `POST /api/v1/users`
  ```json
  {
    "fullName": "Test Operator",
    "email": "test.operator@drishtisuraksha.local",
    "password": "Password@123",
    "phoneNumber": "+91-90000-00010",
    "role": "OPERATOR"
  }
  ```
  * **Expected:** `201 Created` (`passwordHash` is omitted from response).
  * **Error Case:** `409 Conflict` if `email` already exists; `400 Bad Request` for invalid email or short password.
* **Retrieve Users:** `GET /api/v1/users?page=0&size=20` (`200 OK`)

---

## 3. Cameras

* **Register Camera:** `POST /api/v1/cameras`
  ```json
  {
    "cameraName": "Demo South Gate Cam",
    "cameraCode": "CAM-DEMO-004",
    "locationName": "Demo Sector 4 - South Gate (Fictional)",
    "latitude": 28.6100000,
    "longitude": 77.2150000,
    "streamUrl": "rtsp://demo-stream.local/cam04"
  }
  ```
  * **Expected:** `201 Created`
  * **Error Case:** `409 Conflict` for duplicate `cameraCode`; `400 Bad Request` for out-of-range coordinates.
* **Retrieve Cameras:** `GET /api/v1/cameras` (`200 OK`)

---

## 4. Incidents

* **Create Incident:** `POST /api/v1/incidents`
  ```json
  {
    "cameraId": 1,
    "incidentType": "FIRE",
    "description": "Smoke detected near Demo Sector 1",
    "severity": "HIGH",
    "latitude": 28.6139000,
    "longitude": 77.2090000
  }
  ```
  * **Expected:** `201 Created` with `status: "PENDING_VERIFICATION"` and auto-generated `incidentCode` (`DS-2026-XXXX`).
  * **Error Case:** `400 Bad Request` if the referenced camera is `OFFLINE` or `MAINTENANCE`.
* **Retrieve Incidents:** `GET /api/v1/incidents?page=0&size=20` (`200 OK`)

---

## 5. AI Detections

* **Record AI Detection:** `POST /api/v1/ai/detections`
  ```json
  {
    "cameraId": 1,
    "incidentId": 1,
    "detectionType": "FIRE_SMOKE_CANDIDATE",
    "modelName": "yolov8-safety-demo",
    "confidenceScore": 0.8950,
    "detectionDetails": { "frame": 1024, "boxes": 1 },
    "evidencePath": "/evidence/demo/frame1024.jpg"
  }
  ```
  * **Expected:** `201 Created`. Does **not** auto-verify the linked incident.
  * **Error Case:** `400 Bad Request` if `confidenceScore` is outside `[0.0, 1.0]`.

---

## 6. Incident Verification

* **Verify Incident:** `POST /api/v1/incidents/{id}/verify`
  ```json
  {
    "verifiedByUserId": 2,
    "remarks": "Confirmed via live CCTV feed."
  }
  ```
  * **Expected:** `201 Created`. Appends to `incident_verifications` and updates incident status to `VERIFIED`.
* **Mark False Alarm:** `POST /api/v1/incidents/{id}/mark-false-alarm`

---

## 7. Simulated Dispatch

* **Create Dispatch:** `POST /api/v1/dispatch`
  ```json
  {
    "incidentId": 1,
    "teamId": 1,
    "requestedByUserId": 2,
    "dispatchNotes": "Simulated ambulance dispatch"
  }
  ```
  * **Expected:** `201 Created` (only if incident is `VERIFIED` and team is `AVAILABLE`).
  * **Error Case:** `400 Bad Request` if incident is `PENDING_VERIFICATION` or `FALSE_ALARM`, or if team is `BUSY`/`OFFLINE`. `409 Conflict` if an active dispatch already exists for the incident.

---

## 8. Dashboard Summary

* **Summary:** `GET /api/v1/dashboard/summary` (`200 OK`)
* **By Severity:** `GET /api/v1/dashboard/incidents-by-severity` (`200 OK`)
* **By Type:** `GET /api/v1/dashboard/incidents-by-type` (`200 OK`)
* **Recent Incidents:** `GET /api/v1/dashboard/recent-incidents` (`200 OK`)
