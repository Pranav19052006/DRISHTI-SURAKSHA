"""Tests for health, service info, and model status endpoints."""

from fastapi.testclient import TestClient
from app.main import app

client = TestClient(app)


def test_health_endpoint():
    resp = client.get("/health")
    assert resp.status_code == 200
    body = resp.json()
    assert body["status"] == "healthy"
    assert "python_version" in body
    assert "available_modules" in body


def test_service_info_endpoint():
    resp = client.get("/api/v1/ai/info")
    assert resp.status_code == 200
    body = resp.json()
    assert body["human_verification_required"] is True
    assert "object" in body["available_modules"]


def test_models_status_endpoint():
    resp = client.get("/api/v1/ai/models/status")
    assert resp.status_code == 200
    models = resp.json()["models"]
    assert any(m["module"] == "external_onnx_yolo" and m["status"] == "NOT_LOADED" for m in models)
