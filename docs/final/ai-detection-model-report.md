# AI Detection Model Report — DRISHTI SURAKSHA

## 1. Runtime Environment
- **Python:** 3.11.9
- **OpenCV:** 5.1.0.95 (CPU)
- **Model Weights Folder (`ai-service/models/`):** Contains `README.md` only; no `.pt` or `.onnx` weights are bundled in the repository.

## 2. Implemented Detection Modules

### A. Knife-Like Object Detection (`ai-service/app/services/knife_detection.py`)
- **Detection Type:** `KNIFE_LIKE_OBJECT` (or `NO_THREAT_OBJECT` when no candidate is found).
- **Model Mode:**
  - Checks for optional `models/yolov8n.onnx` via OpenCV DNN.
  - When absent, uses `opencv-knife-heuristic-experimental` (`is_experimental=True`) combining Canny edge contours, aspect-ratio filtering, and metallic/low-saturation region scoring.
- **Safety Guardrail:** Always returns `incident_verified=False` and `human_verification_required=True`. Never identifies people as criminals.

### B. Fire and Smoke Detection (`ai-service/app/services/smoke_fire_detection.py`)
- **Detection Types:** `FIRE`, `SMOKE`.
- **Method:** HSV color-space flame/smoke segmentation and morphological contour analysis (`is_experimental=True` baseline).

### C. Road Accident Indicator Detection (`ai-service/app/services/accident_analysis.py`)
- **Detection Type:** `POSSIBLE_ACCIDENT_INDICATOR`.
- **Method:** Temporal multi-frame motion and sudden deceleration / overlap heuristic across video frames.

## 3. False-Positive Reduction
- **Repeated-Frame Confirmation (`FrameConfirmationBuffer`):** Requires `required_hits=3` positive detections within a sliding window of `window_size=5` frames before `MobileCameraService` submits a detection to the Java backend.
- **Human-in-the-Loop Rule:** AI outputs are strictly observations (`Awaiting Human Verification`). Neither Python nor Java automatically verifies an incident or initiates an outgoing call without human operator confirmation.
