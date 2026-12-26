"""Tests for upload validation, corrupt files, unsupported types, and schema rules."""

import pytest
from fastapi.testclient import TestClient
from pydantic import ValidationError
from app.main import app
from app.models.detection_result import DetectionResult

client = TestClient(app)


def test_unsupported_file_type():
    resp = client.post(
        "/api/v1/ai/detect/image",
        files={"file": ("notes.txt", b"hello", "text/plain")},
    )
    assert resp.status_code == 415


def test_empty_file_rejected():
    resp = client.post(
        "/api/v1/ai/detect/image",
        files={"file": ("empty.jpg", b"", "image/jpeg")},
    )
    assert resp.status_code == 400


def test_oversized_file_rejected(monkeypatch):
    from app.core import config
    settings = config.get_settings()
    monkeypatch.setattr(settings, "max_image_size_bytes", 10)
    resp = client.post(
        "/api/v1/ai/detect/image",
        files={"file": ("big.jpg", b"0" * 50, "image/jpeg")},
    )
    assert resp.status_code == 413


def test_invalid_corrupt_image_rejected():
    resp = client.post(
        "/api/v1/ai/detect/image",
        files={"file": ("corrupt.jpg", b"not-a-real-jpeg", "image/jpeg")},
    )
    assert resp.status_code == 400


def test_corrupt_video_rejected():
    resp = client.post(
        "/api/v1/ai/detect/video",
        files={"file": ("corrupt.mp4", b"not-a-real-video", "video/mp4")},
    )
    assert resp.status_code == 400


def test_unsupported_detection_type_rejected():
    resp = client.post(
        "/api/v1/ai/detect/unknown_module",
        files={"file": ("frame.jpg", b"fakebytes", "image/jpeg")},
    )
    assert resp.status_code == 400


def test_confidence_score_validation_and_human_verification_rule():
    with pytest.raises(ValidationError):
        DetectionResult(
            detection_type="SMOKE",
            confidence=1.5,
            observation="Invalid confidence",
            model_name="test-model",
            processing_time_ms=10,
        )

    valid = DetectionResult(
        detection_type="SMOKE",
        confidence=0.72,
        observation="Smoke-like region",
        model_name="test-model",
        processing_time_ms=10,
    )
    assert valid.incident_verified is False
    assert valid.human_verification_required is True
