"""Android Mobile Camera (IP Webcam / HTTP MJPEG / RTSP) streaming & AI monitoring service."""

import threading
import time
from datetime import datetime, timezone
from typing import Iterator, List, Optional
from urllib.parse import urlparse
import cv2
import numpy as np
from fastapi import HTTPException
from app.core.logging_config import logger
from app.models.detection_result import DetectionResult
from app.services.backend_client import JavaBackendClient
from app.services.frame_confirmation import FrameConfirmationBuffer
from app.services.image_service import accident_service, knife_service, smoke_fire_service


class MobileCameraService:
    """Manages connection to a Wi-Fi Android IP Webcam stream and background AI monitoring."""

    def __init__(self) -> None:
        self._lock = threading.Lock()
        self._cap: Optional[cv2.VideoCapture] = None
        self._stream_url: Optional[str] = None
        self._camera_id: Optional[int] = None
        self._bearer_token: Optional[str] = None
        self._connected: bool = False
        self._monitoring: bool = False
        self._stop_event = threading.Event()
        self._thread: Optional[threading.Thread] = None
        self._latest_frame: Optional[np.ndarray] = None
        self._last_frame_at: Optional[str] = None
        self._last_error: Optional[str] = None
        self._recent_alerts: List[dict] = []
        self._confirmation = FrameConfirmationBuffer(required_hits=2, window_size=4)
        self._backend_client = JavaBackendClient()

    def connect(self, stream_url: str, camera_id: Optional[int] = None, bearer_token: Optional[str] = None) -> dict:
        raw = stream_url.strip()
        source: int | str
        if raw in {"0", "1", "webcam://0", "webcam://1"}:
            source = int(raw.replace("webcam://", ""))
        else:
            parsed = urlparse(raw)
            if parsed.scheme not in {"http", "https", "rtsp"} or not parsed.netloc:
                raise HTTPException(status_code=400, detail="Invalid camera URL. Use http://, https://, rtsp://, or webcam://0")
            source = raw

        self.disconnect()

        cap = cv2.VideoCapture(source) if isinstance(source, int) else cv2.VideoCapture(source, cv2.CAP_FFMPEG)
        if not cap.isOpened():
            cap.release()
            self._last_error = "Failed to open mobile camera stream."
            raise HTTPException(status_code=502, detail="Unable to connect to mobile camera stream URL.")

        ok, frame = False, None
        for _ in range(3):
            ok, frame = cap.read()
            if ok and frame is not None:
                break
            time.sleep(0.2)
        if not ok or frame is None:
            cap.release()
            self._last_error = "Connected to URL, but no video frames received."
            raise HTTPException(status_code=502, detail="Mobile camera stream opened but returned no frames.")

        with self._lock:
            self._cap = cap
            self._stream_url = stream_url.strip()
            self._camera_id = camera_id
            self._bearer_token = bearer_token
            self._connected = True
            self._latest_frame = frame
            self._last_frame_at = datetime.now(timezone.utc).isoformat()
            self._last_error = None
            self._stop_event.clear()

        self._thread = threading.Thread(target=self._capture_loop, daemon=True)
        self._thread.start()
        logger.info("Mobile camera connected successfully.")
        return self.get_status()

    def disconnect(self) -> dict:
        self._monitoring = False
        self._stop_event.set()
        if self._thread and self._thread.is_alive():
            self._thread.join(timeout=2.0)
        with self._lock:
            if self._cap is not None:
                self._cap.release()
                self._cap = None
            self._connected = False
            self._latest_frame = None
            self._confirmation.reset()
        logger.info("Mobile camera disconnected.")
        return self.get_status()

    def start_monitoring(self) -> dict:
        if not self._connected:
            raise HTTPException(status_code=400, detail="Connect a mobile camera before starting AI monitoring.")
        self._confirmation.reset()
        self._monitoring = True
        return self.get_status()

    def stop_monitoring(self) -> dict:
        self._monitoring = False
        return self.get_status()

    def get_status(self) -> dict:
        return {
            "connected": self._connected,
            "camera_status": "CAMERA CONNECTED" if self._connected else "DISCONNECTED",
            "monitoring_active": self._monitoring,
            "ai_status": "AI MONITORING ACTIVE" if self._monitoring else "IDLE",
            "camera_id": self._camera_id,
            "last_frame_at": self._last_frame_at,
            "last_error": self._last_error,
            "recent_alerts": self._recent_alerts[:10],
        }

    def generate_mjpeg(self) -> Iterator[bytes]:
        while self._connected:
            with self._lock:
                frame = self._latest_frame.copy() if self._latest_frame is not None else None
            if frame is None:
                time.sleep(0.1)
                continue
            ok, jpg = cv2.imencode(".jpg", frame)
            if ok:
                yield (
                    b"--frame\r\n"
                    b"Content-Type: image/jpeg\r\n\r\n" + jpg.tobytes() + b"\r\n"
                )
            time.sleep(0.1)

    def _capture_loop(self) -> None:
        prev_frame: Optional[np.ndarray] = None
        last_ai_run = 0.0

        while not self._stop_event.is_set():
            with self._lock:
                cap = self._cap
            if cap is None:
                break

            ok, frame = cap.read()
            if not ok or frame is None:
                self._last_error = "Mobile camera stream interrupted."
                self._connected = False
                self._monitoring = False
                break

            self._last_frame_at = datetime.now(timezone.utc).isoformat()
            now = time.monotonic()

            if self._monitoring and (now - last_ai_run) >= 0.4:
                last_ai_run = now
                self._run_ai_pipeline(prev_frame, frame)
                prev_frame = frame.copy()

            with self._lock:
                self._latest_frame = frame

            time.sleep(0.03)

    def _run_ai_pipeline(self, prev_frame: Optional[np.ndarray], frame: np.ndarray) -> None:
        sf = smoke_fire_service.detect(frame, camera_id=self._camera_id)
        kn = knife_service.detect(frame, camera_id=self._camera_id)

        sf_hit = sf.detection_type in {"FIRE", "SMOKE"}
        kn_hit = kn.detection_type == "KNIFE_LIKE_OBJECT"

        self._handle_candidate(sf, sf_hit, frame)
        self._handle_candidate(kn, kn_hit, frame)

        if not (sf_hit or kn_hit):
            h, w = frame.shape[:2]
            cv2.rectangle(frame, (12, 12), (max(20, w - 12), max(20, h - 12)), (0, 200, 0), 3)
            cv2.putText(frame, "SAFE: NO THREAT DETECTED", (22, 38),
                        cv2.FONT_HERSHEY_SIMPLEX, 0.7, (0, 200, 0), 2)

    def _handle_candidate(self, res: DetectionResult, is_hit: bool, frame: np.ndarray) -> None:
        confirmed = self._confirmation.record(res.detection_type, is_hit)
        if is_hit:
            for box in res.bounding_boxes:
                b = box.bounding_box
                # Red square/rectangle in BGR when knife/fire/threat is detected
                cv2.rectangle(frame, (b.x1, b.y1), (b.x2, b.y2), (0, 0, 255), 3)
                cv2.putText(frame, f"{box.class_name} {int(box.confidence * 100)}%", (b.x1, max(20, b.y1 - 8)),
                            cv2.FONT_HERSHEY_SIMPLEX, 0.6, (0, 0, 255), 2)
            cv2.putText(frame, f"ALERT: {res.detection_type}", (22, 38),
                        cv2.FONT_HERSHEY_SIMPLEX, 0.7, (0, 0, 255), 2)

        if is_hit and confirmed:
            alert_entry = {
                "detection_type": res.detection_type,
                "confidence": res.confidence,
                "observation": res.observation,
                "timestamp": res.timestamp,
                "confirmed_across_frames": True,
                "incident_verified": False,
            }
            self._recent_alerts.insert(0, alert_entry)
            self._recent_alerts = self._recent_alerts[:20]
            if self._camera_id is not None:
                self._backend_client.submit_detection(res, bearer_token=self._bearer_token)


mobile_camera_service = MobileCameraService()
