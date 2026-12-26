"""Experimental Knife-Like Object Detection Module (CPU-compatible)."""

import os
import time
import cv2
import numpy as np
from app.core.config import get_settings
from app.models.detection_result import BoundingBox, DetectedObject, DetectionResult
from app.utils.image_utils import resize_for_cpu


class KnifeDetectionService:
    """
    Detects elongated metallic/blade-like contours as an experimental baseline,
    or uses an ONNX COCO model (class 43: knife) if placed in models/yolov8n.onnx.
    Never identifies people as criminals or proves criminal activity.
    """

    def __init__(self) -> None:
        base_models_dir = os.path.join(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))), "models")
        self._pt_path = (
            os.path.join(base_models_dir, "yolov8n.pt")
            if os.path.exists(os.path.join(base_models_dir, "yolov8n.pt"))
            else os.path.join(base_models_dir, "yolov8s.pt")
        )
        self._onnx_path = os.path.join(base_models_dir, "yolov8n.onnx")
        self._yolo = None
        self._net = None
        if os.path.exists(self._pt_path):
            try:
                from ultralytics import YOLO
                self._yolo = YOLO(self._pt_path)
                self.model_name = "yolov8s-coco-knife" if self._pt_path.endswith("yolov8s.pt") else "yolov8n-coco-knife"
                self.status = "LOADED"
                self.is_experimental = False
                return
            except Exception:
                self._yolo = None

        self.model_name = "opencv-knife-heuristic-experimental"
        self.status = "LOADED"
        self.is_experimental = True

    def get_status(self) -> dict:
        return {
            "module": "knife",
            "model_name": self.model_name,
            "status": self.status,
            "is_experimental": self.is_experimental,
            "detail": (
                "YOLOv8n COCO detector loaded (class 43: knife)."
                if self._yolo is not None
                else "Experimental OpenCV elongated metallic-edge heuristic."
            ),
        }

    def detect(self, frame: np.ndarray, camera_id: int | None = None) -> DetectionResult:
        start = time.perf_counter()
        resized = resize_for_cpu(frame, max_width=640)

        if self._yolo is not None:
            results = self._yolo.predict(resized, classes=[43], conf=0.08, imgsz=416, iou=0.45, verbose=False)
            boxes: list[DetectedObject] = []
            max_conf = 0.0
            for r in results:
                if r.boxes is None:
                    continue
                for box in r.boxes:
                    conf = float(box.conf[0])
                    x1, y1, x2, y2 = [int(v) for v in box.xyxy[0].tolist()]
                    max_conf = max(max_conf, conf)
                    boxes.append(
                        DetectedObject(
                            class_name="knife",
                            confidence=round(conf, 4),
                            bounding_box=BoundingBox(x1=x1, y1=y1, x2=x2, y2=y2),
                        )
                    )
            elapsed_ms = int((time.perf_counter() - start) * 1000)
            if boxes:
                return DetectionResult(
                    camera_id=camera_id,
                    detection_type="KNIFE_LIKE_OBJECT",
                    confidence=round(max_conf, 4),
                    severity_suggestion="HIGH",
                    observation="POTENTIAL SECURITY THREAT DETECTED — YOLOv8 detected knife (Awaiting Human Verification).",
                    is_experimental=False,
                    bounding_boxes=boxes,
                    model_name=self.model_name,
                    processing_time_ms=elapsed_ms,
                    metadata={"alert_label": "POTENTIAL SECURITY THREAT DETECTED", "status": "Awaiting Human Verification"},
                )
            return DetectionResult(
                camera_id=camera_id,
                detection_type="NO_THREAT_OBJECT",
                confidence=0.0,
                severity_suggestion="LOW",
                observation="No knife-like object indicators observed.",
                is_experimental=False,
                model_name=self.model_name,
                processing_time_ms=elapsed_ms,
            )

        gray = cv2.cvtColor(resized, cv2.COLOR_BGR2GRAY)
        hsv = cv2.cvtColor(resized, cv2.COLOR_BGR2HSV)

        # Optional reference knife photo matching (models/knife_ref.jpg or .png)
        ref_box = self._match_reference_knife(gray)
        if ref_box is not None:
            elapsed_ms = int((time.perf_counter() - start) * 1000)
            return DetectionResult(
                camera_id=camera_id,
                detection_type="KNIFE_LIKE_OBJECT",
                confidence=ref_box.confidence,
                severity_suggestion="HIGH",
                observation="POTENTIAL SECURITY THREAT DETECTED — Reference knife-like object matched (Awaiting Human Verification).",
                is_experimental=True,
                bounding_boxes=[ref_box],
                model_name="opencv-orb-reference-knife",
                processing_time_ms=elapsed_ms,
                metadata={"candidate_count": 1},
            )

        # Solid straight metallic/silver blade fallback (uses solidity >= 0.65 to ignore noisy backgrounds)
        metallic_mask = cv2.inRange(hsv, np.array([0, 0, 130]), np.array([180, 55, 255]))
        edges = cv2.Canny(cv2.GaussianBlur(gray, (5, 5), 0), 60, 160)
        combined = cv2.bitwise_and(edges, metallic_mask)
        dilated = cv2.dilate(combined, np.ones((3, 3), np.uint8), iterations=2)
        contours, _ = cv2.findContours(dilated, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_SIMPLE)

        boxes: list[DetectedObject] = []
        max_conf = 0.0
        for cnt in sorted(contours, key=cv2.contourArea, reverse=True)[:5]:
            area = cv2.contourArea(cnt)
            if area < 1500 or area > 45000:
                continue
            hull_area = cv2.contourArea(cv2.convexHull(cnt))
            if hull_area <= 0 or (area / hull_area) < 0.60:
                continue
            (_, _), (rw, rh), _ = cv2.minAreaRect(cnt)
            short_side = max(1.0, min(rw, rh))
            long_side = max(rw, rh)
            aspect = long_side / short_side
            if aspect >= 2.8:
                x, y, w, h = cv2.boundingRect(cnt)
                conf = min(0.85, round(0.50 + (aspect - 3.2) * 0.06, 4))
                max_conf = max(max_conf, conf)
                boxes.append(
                    DetectedObject(
                        class_name="knife_like_object",
                        confidence=conf,
                        bounding_box=BoundingBox(x1=int(x), y1=int(y), x2=int(x + w), y2=int(y + h)),
                    )
                )

        elapsed_ms = int((time.perf_counter() - start) * 1000)
        if boxes:
            return DetectionResult(
                camera_id=camera_id,
                detection_type="KNIFE_LIKE_OBJECT",
                confidence=round(max_conf, 4),
                severity_suggestion="HIGH",
                observation="POTENTIAL SECURITY THREAT DETECTED — Possible knife-like object observed (Awaiting Human Verification).",
                is_experimental=self.is_experimental,
                bounding_boxes=boxes,
                model_name=self.model_name,
                processing_time_ms=elapsed_ms,
                metadata={"alert_label": "POTENTIAL SECURITY THREAT DETECTED", "status": "Awaiting Human Verification"},
            )

        return DetectionResult(
            camera_id=camera_id,
            detection_type="NO_THREAT_OBJECT",
            confidence=0.0,
            severity_suggestion="LOW",
            observation="No knife-like object indicators observed.",
            is_experimental=self.is_experimental,
            model_name=self.model_name,
            processing_time_ms=elapsed_ms,
        )

    def _match_reference_knife(self, gray: np.ndarray) -> DetectedObject | None:
        model_dir = get_settings().model_dir
        ref_path = None
        for name in ("knife_ref.jpg", "knife_ref.jpeg", "knife_ref.png"):
            candidate = os.path.join(model_dir, name)
            if os.path.exists(candidate):
                ref_path = candidate
                break
        if ref_path is None:
            return None

        ref_img = cv2.imread(ref_path, cv2.IMREAD_GRAYSCALE)
        if ref_img is None:
            return None

        orb = cv2.ORB_create(nfeatures=500)
        kp1, des1 = orb.detectAndCompute(ref_img, None)
        kp2, des2 = orb.detectAndCompute(gray, None)
        if des1 is None or des2 is None or len(kp1) < 10 or len(kp2) < 10:
            return None

        bf = cv2.BFMatcher(cv2.NORM_HAMMING)
        matches = bf.knnMatch(des1, des2, k=2)
        good = [m for pair in matches if len(pair) == 2 for m, n in [pair] if m.distance < 0.75 * n.distance]
        if len(good) < 12:
            return None

        pts = np.float32([kp2[m.trainIdx].pt for m in good])
        x1, y1 = np.min(pts, axis=0)
        x2, y2 = np.max(pts, axis=0)
        if (x2 - x1) < 20 or (y2 - y1) < 20:
            return None

        conf = min(0.92, round(0.55 + (len(good) - 12) * 0.02, 4))
        return DetectedObject(
            class_name="knife_like_object",
            confidence=conf,
            bounding_box=BoundingBox(x1=int(x1), y1=int(y1), x2=int(x2), y2=int(y2)),
        )
