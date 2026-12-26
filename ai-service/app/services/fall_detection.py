"""Experimental Human Fall Posture Analysis (temporal + aspect-ratio heuristic)."""

import time
from typing import List
import numpy as np
from app.models.detection_result import BoundingBox, DetectedObject, DetectionResult
from app.services.object_detection import ObjectDetectionService


class FallDetectionService:
    """
    Experimental fall-posture baseline.
    A single static image cannot reliably distinguish sitting/bending from a fall.
    """

    def __init__(self, object_service: ObjectDetectionService) -> None:
        self.object_service = object_service
        self.model_name = "opencv-temporal-posture-fall-experimental"
        self.status = "LOADED"

    def get_status(self) -> dict:
        return {
            "module": "fall",
            "model_name": self.model_name,
            "status": self.status,
            "is_experimental": True,
            "detail": "Experimental posture/aspect-ratio heuristic; requires multi-frame context.",
        }

    def analyze_frame(
        self, frame: np.ndarray, camera_id: int | None = None, is_single_image: bool = True
    ) -> DetectionResult:
        start = time.perf_counter()
        obj_res = self.object_service.detect(frame, camera_id=camera_id)

        suspects: List[DetectedObject] = []
        for obj in obj_res.bounding_boxes:
            w = obj.bounding_box.x2 - obj.bounding_box.x1
            h = obj.bounding_box.y2 - obj.bounding_box.y1
            # A horizontal bounding box (width > height) can be a posture indicator, never proof.
            if h > 0 and (w / float(h)) > 1.15:
                suspects.append(
                    DetectedObject(
                        class_name="possible_fall_posture",
                        confidence=min(0.65, obj.confidence),
                        bounding_box=BoundingBox(**obj.bounding_box.model_dump()),
                    )
                )

        elapsed_ms = int((time.perf_counter() - start) * 1000)
        if suspects and not is_single_image:
            conf = max(s.confidence for s in suspects)
            obs = "Possible horizontal posture detected across video sample (experimental; verify)."
            det_type = "FALL_INDICATOR"
        elif suspects:
            conf = 0.35
            obs = "Uncertain posture indicator on single image; temporal video frames required."
            det_type = "UNCERTAIN_POSTURE"
        else:
            conf = 0.0
            obs = "No fall-like posture indicators observed."
            det_type = "NO_FALL_INDICATOR"

        return DetectionResult(
            camera_id=camera_id,
            detection_type=det_type,
            confidence=round(conf, 4),
            severity_suggestion="MEDIUM" if det_type == "FALL_INDICATOR" else "LOW",
            observation=obs,
            is_experimental=True,
            bounding_boxes=suspects,
            model_name=self.model_name,
            processing_time_ms=elapsed_ms,
            metadata={"single_image_limitation": is_single_image},
        )
