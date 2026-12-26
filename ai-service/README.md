# DRISHTI SURAKSHA — Python AI Detection Service

An independent FastAPI + OpenCV microservice that performs CPU-compatible computer vision analysis on uploaded images and sampled video clips.

## Architecture Rules
- Communicates with the Java Spring Boot backend strictly via REST (`http://localhost:8080/api/v1/ai/detections`).
- **Never** connects directly to MySQL.
- **Never** marks incidents as verified (`incident_verified` is always `false`, `human_verification_required` is always `true`).

## Setup & Running (Windows PowerShell)

```powershell
cd c:\Users\prana\OneDrive\Desktop\pbl\DRISHTI-SURAKSHA\ai-service
.\venv\Scripts\Activate.ps1
pip install -r requirements.txt
uvicorn app.main:app --reload --host 127.0.0.1 --port 8000
```

## Endpoints
- `GET /health`
- `GET /api/v1/ai/info`
- `GET /api/v1/ai/models/status`
- `POST /api/v1/ai/detect/image`
- `POST /api/v1/ai/detect/video`
- `POST /api/v1/ai/detect/{detection_type}` (`object`, `smoke_fire`, `fall`, `accident`, `crowd`)
- Interactive Swagger UI: `http://127.0.0.1:8000/docs`

## Running Tests
```powershell
cd c:\Users\prana\OneDrive\Desktop\pbl\DRISHTI-SURAKSHA\ai-service
.\venv\Scripts\pytest.exe -v
```
