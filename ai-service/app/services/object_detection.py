"""Object / Person Detection Service using OpenCV HOG + optional ONNX model."""

import time
import cv2
import numpy as np
from app.core.logging_config import logger
from app.models.detection_result import BoundingBox, DetectedObject, DetectionResult
from app.utils.image_utils import resize_for_cpu


class ObjectDetectionService:
    """Lazy-loads OpenCV HOG People Detector if available, or contour-based region detector."""

    def __init__(self) -> None:
        self._hog = None
        self._use_hog = False
        self.model_name = "opencv-object-region-detector-v1"
        self.status = "NOT_LOADED"

    def _ensure_loaded(self) -> None:
        if self.status == "LOADED":
            return
        hog_cls = getattr(cv2, "HOGDescriptor", None)
        if hog_cls is not None and hasattr(cv2, "HOGDescriptor_getDefaultPeopleDetector"):
            logger.info("Initializing OpenCV HOG People Detector...")
            hog = hog_cls()
            hog.setSVMDetector(cv2.HOGDescriptor_getDefaultPeopleDetector())
            self._hog = hog
            self._use_hog = True
            self.model_name = "opencv-hog-pedestrian-v1"
        else:
            logger.info("Initializing OpenCV contour-based object region detector...")
            self._use_hog = False
            self.model_name = "opencv-contour-region-v1"
        self.status = "LOADED"

    def get_status(self) -> dict:
        return {
            "module": "object",
            "model_name": self.model_name,
            "status": self.status,
            "is_experimental": not self._use_hog,
            "detail": "OpenCV CPU detector (Apache-2.0).",
        }

    def detect(self, frame: np.ndarray, camera_id: int | None = None) -> DetectionResult:
        start = time.perf_counter()
        self._ensure_loaded()
        resized = resize_for_cpu(frame, max_width=800)

        detected_objects: list[DetectedObject] = []
        max_conf = 0.0

        if self._use_hog and self._hog is not None:
            boxes, weights = self._hog.detectMultiScale(
                resized, winStride=(8, 8), padding=(8, 8), scale=1.05
            )
            for (x, y, w, h), weight in zip(boxes, weights):
                conf = float(min(1.0, max(0.0, float(weight) / 2.0)))
                max_conf = max(max_conf, conf)
                detected_objects.append(
                    DetectedObject(
                        class_name="person",
                        confidence=round(conf, 4),
                        bounding_box=BoundingBox(x1=int(x), y1=int(y), x2=int(x + w), y2=int(y + h)),
                    )
                )
        else:
            gray = cv2.cvtColor(resized, cv2.COLOR_BGR2GRAY)
            edges = cv2.Canny(cv2.GaussianBlur(gray, (5, 5), 0), 50, 150)
            contours, _ = cv2.findContours(edges, cv2.RETR_EXTERNAL, cv2.CHAIN_APPROX_SIMPLE)
            for cnt in sorted(contours, key=cv2.contourArea, reverse=True)[:10]:
                if cv2.contourArea(cnt) < 900:
                    continue
                x, y, w, h = cv2.boundingRect(cnt)
                conf = 0.50
                max_conf = max(max_conf, conf)
                detected_objects.append(
                    DetectedObject(
                        class_name="object_region",
                        confidence=conf,
                        bounding_box=BoundingBox(x1=int(x), y1=int(y), x2=int(x + w), y2=int(y + h)),
                    )
                )

        elapsed_ms = int((time.perf_counter() - start) * 1000)
        count = len(detected_objects)
        observation = (
            f"Detected {count} person(s). Object presence alone is not an emergency."
            if count > 0
            else "No target objects detected."
        )

        return DetectionResult(
            camera_id=camera_id,
            detection_type="OBJECT_DETECTION",
            confidence=round(max_conf, 4),
            severity_suggestion="LOW",
            observation=observation,
            is_experimental=False,
            bounding_boxes=detected_objects,
            model_name=self.model_name,
            processing_time_ms=elapsed_ms,
            metadata={"object_count": count},
        )
