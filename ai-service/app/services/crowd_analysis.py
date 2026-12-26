"""Experimental Crowd Movement & Density Analysis (anonymous aggregate metrics)."""

import time
import numpy as np
from app.models.detection_result import DetectionResult
from app.services.object_detection import ObjectDetectionService


class CrowdAnalysisService:
    """
    Estimates aggregate crowd count without identifying individuals or inferring intent.
    """

    def __init__(self, object_service: ObjectDetectionService) -> None:
        self.object_service = object_service
        self.model_name = "opencv-crowd-density-experimental"
        self.status = "LOADED"

    def get_status(self) -> dict:
        return {
            "module": "crowd",
            "model_name": self.model_name,
            "status": self.status,
            "is_experimental": True,
            "detail": "Experimental aggregate crowd-count estimator; does not identify individuals.",
        }

    def analyze(self, frame: np.ndarray, camera_id: int | None = None) -> DetectionResult:
        start = time.perf_counter()
        obj_res = self.object_service.detect(frame, camera_id=camera_id)
        count = len(obj_res.bounding_boxes)
        elapsed_ms = int((time.perf_counter() - start) * 1000)

        if count >= 8:
            det_type = "CROWD_DENSITY_ELEVATED"
            conf = 0.65
            sev = "MEDIUM"
            obs = f"Elevated crowd count observed ({count} people detected; no individual identification)."
        else:
            det_type = "CROWD_DENSITY_NORMAL"
            conf = obj_res.confidence
            sev = "LOW"
            obs = f"Approximate people count: {count} (aggregate observation only)."

        return DetectionResult(
            camera_id=camera_id,
            detection_type=det_type,
            confidence=round(conf, 4),
            severity_suggestion=sev,
            observation=obs,
            is_experimental=True,
            bounding_boxes=obj_res.bounding_boxes,
            model_name=self.model_name,
            processing_time_ms=elapsed_ms,
            metadata={"approximate_people_count": count},
        )
