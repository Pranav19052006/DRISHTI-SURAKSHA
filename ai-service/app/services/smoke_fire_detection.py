"""Experimental Smoke and Fire Baseline Detection using OpenCV HSV color & morphology."""

import os
import time
import cv2
import numpy as np
from app.models.detection_result import BoundingBox, DetectedObject, DetectionResult
from app.services.confidence_service import suggest_severity
from app.utils.image_utils import resize_for_cpu


class SmokeFireDetectionService:
    """
    Uses a fine-tuned YOLOv8n D-Fire model (models/fire_smoke_yolov8n.pt) when available,
    with an experimental HSV/BGR baseline fallback.
    Always requires human operator verification.
    """

    def __init__(self) -> None:
        base_models_dir = os.path.join(
            os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))), "models"
        )
        self._pt_path = os.path.join(base_models_dir, "fire_smoke_yolov8n.pt")
        self._yolo = None
        if os.path.exists(self._pt_path):
            try:
                from ultralytics import YOLO
                self._yolo = YOLO(self._pt_path)
                self.model_name = "yolov8n-d-fire-smoke"
                self.status = "LOADED"
                self.is_experimental = False
                return
            except Exception:
                self._yolo = None

        self.model_name = "opencv-hsv-smoke-fire-baseline"
        self.status = "LOADED"
        self.is_experimental = True

    def get_status(self) -> dict:
        return {
            "module": "smoke_fire",
            "model_name": self.model_name,
            "status": self.status,
            "is_experimental": self.is_experimental,
            "detail": (
                "Fine-tuned YOLOv8n fire/smoke detector loaded (D-Fire: smoke, fire)."
                if self._yolo is not None
                else "Experimental HSV baseline; not production-grade fire/smoke accuracy."
            ),
        }

    def detect(self, frame: np.ndarray, camera_id: int | None = None) -> DetectionResult:
        start = time.perf_counter()
        resized = resize_for_cpu(frame, max_width=640)

        if self._yolo is not None:
            results = self._yolo.predict(resized, conf=0.15, imgsz=416, verbose=False)
            boxes: list[DetectedObject] = []
            max_fire_conf = 0.0
            max_smoke_conf = 0.0
            for r in results:
                if r.boxes is None:
                    continue
                for box in r.boxes:
                    cls_id = int(box.cls[0])
                    conf = float(box.conf[0])
                    # Keep smoke threshold higher (0.35) to prevent false alarms, while allowing smaller lighter flames (0.15)
                    if cls_id != 1 and conf < 0.35:
                        continue
                    x1, y1, x2, y2 = [int(v) for v in box.xyxy[0].tolist()]
                    label = "fire" if cls_id == 1 else "smoke"
                    if cls_id == 1:
                        max_fire_conf = max(max_fire_conf, conf)
                    else:
                        max_smoke_conf = max(max_smoke_conf, conf)
                    boxes.append(
                        DetectedObject(
                            class_name=label,
                            confidence=round(conf, 4),
                            bounding_box=BoundingBox(x1=x1, y1=y1, x2=x2, y2=y2),
                        )
                    )
            elapsed_ms = int((time.perf_counter() - start) * 1000)
            if boxes:
                det_type = "FIRE" if max_fire_conf >= max_smoke_conf else "SMOKE"
                top_conf = round(max(max_fire_conf, max_smoke_conf), 4)
                return DetectionResult(
                    camera_id=camera_id,
                    detection_type=det_type,
                    confidence=top_conf,
                    severity_suggestion=suggest_severity(det_type, top_conf),
                    observation=f"POTENTIAL {det_type} DETECTED — YOLOv8 fire/smoke model (Awaiting Human Verification).",
                    is_experimental=False,
                    bounding_boxes=boxes,
                    model_name=self.model_name,
                    processing_time_ms=elapsed_ms,
                )
            return DetectionResult(
                camera_id=camera_id,
                detection_type="NO_SMOKE_FIRE",
                confidence=0.0,
                severity_suggestion="LOW",
                observation="No fire or smoke detected by YOLOv8.",
                is_experimental=False,
                model_name=self.model_name,
                processing_time_ms=elapsed_ms,
            )

        hsv = cv2.cvtColor(resized, cv2.COLOR_BGR2HSV)
        total_pixels = float(resized.shape[0] * resized.shape[1])

        # True fire check: HSV orange/red + strict BGR (R > 215, R > G + 55, R > B + 100) so yellow plastic doesn't trigger
        b_ch, g_ch, r_ch = cv2.split(resized)
        bgr_fire = (r_ch > 215) & (r_ch.astype(np.int16) - g_ch.astype(np.int16) > 55) & (r_ch.astype(np.int16) - b_ch.astype(np.int16) > 100)
        bgr_fire_mask = (bgr_fire.astype(np.uint8)) * 255

        flame_outer = cv2.bitwise_and(
            cv2.inRange(hsv, np.array([0, 150, 200]), np.array([32, 255, 255])),
            bgr_fire_mask,
        )
        flame_core = cv2.inRange(hsv, np.array([0, 0, 245]), np.array([40, 140, 255]))
        outer_dilated = cv2.dilate(flame_outer, np.ones((11, 11), np.uint8), iterations=1)
        core_near_flame = cv2.bitwise_and(flame_core, outer_dilated)
        flame_mask = cv2.bitwise_or(flame_outer, core_near_flame)
        # Smoke-like low-saturation haze mask (high threshold to avoid false triggers on plain walls)
        smoke_mask = cv2.inRange(hsv, np.array([0, 0, 140]), np.array([180, 30, 220]))

        flame_ratio = float(cv2.countNonZero(flame_mask)) / total_pixels
        outer_ratio = float(cv2.countNonZero(flame_outer)) / total_pixels
        core_ratio = float(cv2.countNonZero(core_near_flame)) / total_pixels
        smoke_ratio = float(cv2.countNonZero(smoke_mask)) / total_pixels

        boxes: list[DetectedObject] = []
        det_type = "NO_SMOKE_FIRE"
        conf = 0.0
        obs = "No significant smoke-like or flame-like regions detected."

        if outer_ratio >= 0.0008 and core_ratio >= 0.0003 and flame_ratio >= 0.0015:
            boxes = self._extract_boxes(flame_mask, "possible_flame", 0.55, min_area=80)
            if boxes:
                det_type = "FIRE"
                conf = min(0.88, round(0.48 + min(flame_ratio * 18.0, 0.40), 4))
                obs = "Possible flame-like region detected across frame (experimental; requires multi-frame + human verification)."
                for b in boxes:
                    b.confidence = conf
        if det_type == "NO_SMOKE_FIRE" and smoke_ratio >= 0.55:
            det_type = "SMOKE"
            conf = min(0.75, round(0.35 + smoke_ratio * 1.5, 4))
            obs = "Possible smoke-like low-saturation region detected (experimental baseline; verify visually)."
            boxes.extend(self._extract_boxes(smoke_mask, "possible_smoke", conf, min_area=400))

        elapsed_ms = int((time.perf_counter() - start) * 1000)
        return DetectionResult(
            camera_id=camera_id,
            detection_type=det_type,
            confidence=conf,
            severity_suggestion=suggest_severity(det_type, conf) if conf > 0 else "LOW",
            observation=obs,
            is_experimental=True,
            bounding_boxes=boxes,
            model_name=self.model_name,
            processing_time_ms=elapsed_ms,
            metadata={"flame_area_ratio": round(flame_ratio, 4), "smoke_area_ratio": round(smoke_ratio, 4)},
        )

    @staticmethod
    def _extract_boxes(mask: np.ndarray, label: str, conf: float, min_area: int = 400) -> list[DetectedObject]:
        contours, _ = cv2.findContours(mask, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_SIMPLE)
        results: list[DetectedObject] = []
        for cnt in sorted(contours, key=cv2.contourArea, reverse=True)[:5]:
            if cv2.contourArea(cnt) < min_area:
                continue
            x, y, w, h = cv2.boundingRect(cnt)
            results.append(
                DetectedObject(
                    class_name=label,
                    confidence=conf,
                    bounding_box=BoundingBox(x1=int(x), y1=int(y), x2=int(x + w), y2=int(y + h)),
                )
            )
        return results
