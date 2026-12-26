# AI Validation Report — DRISHTI SURAKSHA

- **Runtime:** Python 3.11.9, FastAPI 0.168.4, OpenCV 5.1.0.95 (CPU).
- **Automated Tests (`pytest -v`):** **13 PASSED, 0 FAILED** (`test_health.py`, `test_validation.py`, `test_detection.py`).
- **Live Server Check:** `GET /health` and `GET /api/v1/ai/info` returned HTTP `200` on Uvicorn (`127.0.0.1:8000`).
- **Limitations:** Smoke/fire, fall posture, accident indicator, and crowd density modules are **experimental OpenCV baselines** (`is_experimental: true`); no labelled dataset precision/recall evaluation has been run. AI never auto-verifies incidents or triggers dispatch.
