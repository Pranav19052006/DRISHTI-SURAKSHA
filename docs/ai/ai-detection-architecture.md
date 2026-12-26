# DRISHTI SURAKSHA — AI Detection Architecture

## 1. Processing Pipeline

1. **Upload Validation:** Extension check (`.jpg/.png/.mp4/.avi`), non-empty check, and size limit enforcement (`MAX_IMAGE_SIZE_MB`, `MAX_VIDEO_SIZE_MB`).
2. **CPU-Safe Preprocessing:** Images are decoded in-memory and resized (`resize_for_cpu`); videos are written to a temporary file, sampled at `VIDEO_SAMPLE_FPS`, and deleted in a `finally` block.
3. **Detection Modules:**
   - `object_detection.py`: OpenCV HOG People Detector (Apache 2.0, CPU).
   - `smoke_fire_detection.py`: Experimental HSV color + contour baseline.
   - `fall_detection.py`: Experimental aspect-ratio + temporal posture heuristic.
   - `accident_analysis.py`: Experimental frame-delta motion indicator (`POSSIBLE_ACCIDENT_INDICATOR`).
   - `crowd_analysis.py`: Experimental aggregate crowd-count estimator (no individual identification).
4. **Standardized Output:** Every module returns `DetectionResult` with `incident_verified=False` and `human_verification_required=True`.

## 2. Python-to-Java Integration (Part 7 Contract)

`JavaBackendClient.build_backend_payload(...)` formats `DetectionResult` into Java's `AiDetectionRequest` DTO (`cameraId`, `detectionType`, `modelName`, `confidenceScore`, `detectionDetails`, `evidencePath`, `detectedAt`). In Part 7, service-to-service authentication (`X-AI-Service-Key` or service JWT) will be wired on the Spring Boot side.
