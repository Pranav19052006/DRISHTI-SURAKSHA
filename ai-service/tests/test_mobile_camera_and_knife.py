import numpy as np
from fastapi.testclient import TestClient

from app.main import app
from app.services.frame_confirmation import FrameConfirmationBuffer
from app.services.knife_detection import KnifeDetectionService

client = TestClient(app)


def test_frame_confirmation_requires_repeated_hits():
    buf = FrameConfirmationBuffer(required_hits=3, window_size=5)
    assert buf.record("KNIFE_LIKE_OBJECT", True) is False
    assert buf.record("KNIFE_LIKE_OBJECT", True) is False
    # 3rd hit within window triggers confirmation
    assert buf.record("KNIFE_LIKE_OBJECT", True) is True


def test_knife_detection_returns_unverified_observation():
    service = KnifeDetectionService()
    blank_frame = np.zeros((240, 320, 3), dtype=np.uint8)
    result = service.detect(blank_frame, camera_id=1)

    assert result.detection_type == "NO_THREAT_OBJECT"
    assert result.incident_verified is False
    assert result.human_verification_required is True
    assert result.camera_id == 1


def test_mobile_camera_rejects_invalid_url_and_disconnected_monitoring():
    resp = client.post("/api/v1/ai/camera/connect", json={"stream_url": "ftp://invalid-scheme/video", "camera_id": 1})
    assert resp.status_code == 400

    # Ensure monitoring cannot start before camera is connected
    client.post("/api/v1/ai/camera/disconnect")
    mon_resp = client.post("/api/v1/ai/camera/monitoring/start")
    assert mon_resp.status_code == 400
