"""Tests for valid image/video detection, temp-file cleanup, and backend client resilience."""

import glob
import os
import tempfile
import cv2
import numpy as np
from fastapi.testclient import TestClient
from app.main import app
from app.models.detection_result import DetectionResult
from app.services.backend_client import JavaBackendClient

client = TestClient(app)


def _make_sample_jpeg_bytes() -> bytes:
    img = np.zeros((240, 320, 3), dtype=np.uint8)
    ok, buf = cv2.imencode(".jpg", img)
    assert ok
    return buf.tobytes()


def _make_sample_avi_bytes() -> bytes:
    fd, path = tempfile.mkstemp(suffix=".avi")
    os.close(fd)
    try:
        fourcc = cv2.VideoWriter_fourcc(*"MJPG")
        writer = cv2.VideoWriter(path, fourcc, 10.0, (160, 120))
        for _ in range(5):
            writer.write(np.zeros((120, 160, 3), dtype=np.uint8))
        writer.release()
        with open(path, "rb") as f:
            return f.read()
    finally:
        if os.path.exists(path):
            os.remove(path)


def test_valid_image_upload():
    jpg_bytes = _make_sample_jpeg_bytes()
    resp = client.post(
        "/api/v1/ai/detect/image",
        files={"file": ("test.jpg", jpg_bytes, "image/jpeg")},
        data={"camera_id": "1"},
    )
    assert resp.status_code == 200
    results = resp.json()["results"]
    assert len(results) >= 1
    for r in results:
        assert r["incident_verified"] is False
        assert r["human_verification_required"] is True
        assert 0.0 <= r["confidence"] <= 1.0


def test_valid_video_upload_and_temp_cleanup():
    before = set(glob.glob(os.path.join(tempfile.gettempdir(), "drishti_vid_*")))
    avi_bytes = _make_sample_avi_bytes()
    resp = client.post(
        "/api/v1/ai/detect/video",
        files={"file": ("clip.avi", avi_bytes, "video/x-msvideo")},
        data={"camera_id": "1", "sample_fps": "2"},
    )
    assert resp.status_code == 200
    body = resp.json()
    assert body["sampled_frames"] >= 1
    assert body["incident_verified"] is False
    after = set(glob.glob(os.path.join(tempfile.gettempdir(), "drishti_vid_*")))
    assert before == after


def test_backend_unavailable_handled_gracefully(monkeypatch):
    client_svc = JavaBackendClient()
    monkeypatch.setattr(client_svc.settings, "java_backend_url", "http://127.0.0.1:59999/api/v1")
    sample = DetectionResult(
        camera_id=1,
        detection_type="SMOKE",
        confidence=0.6,
        observation="Test observation",
        model_name="test-model",
        processing_time_ms=5,
    )
    outcome = client_svc.submit_detection(sample)
    assert outcome["submitted"] is False
