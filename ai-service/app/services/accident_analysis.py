"""Experimental Accident Assistance Analysis (motion delta baseline)."""

import time
import cv2
import numpy as np
from app.models.detection_result import DetectionResult
from app.utils.image_utils import resize_for_cpu


class AccidentAnalysisService:
    """
    Experimental accident-assistance module.
    Stopped vehicles or nearby vehicles do NOT prove a collision.
    Always emits POSSIBLE_ACCIDENT_INDICATOR or UNCERTAIN when motion spikes occur.
    """

    def __init__(self) -> None:
        self.model_name = "opencv-motion-accident-indicator-experimental"
        self.status = "LOADED"

    def get_status(self) -> dict:
        return {
            "module": "accident",
            "model_name": self.model_name,
            "status": self.status,
            "is_experimental": True,
            "detail": "Experimental frame-delta indicator; cannot confirm collisions from a single image.",
        }

    def analyze_frames(
        self, prev_frame: np.ndarray | None, curr_frame: np.ndarray, camera_id: int | None = None
    ) -> DetectionResult:
        start = time.perf_counter()
        if prev_frame is None:
            elapsed_ms = int((time.perf_counter() - start) * 1000)
            return DetectionResult(
                camera_id=camera_id,
                detection_type="UNCERTAIN_ACCIDENT_ANALYSIS",
                confidence=0.0,
                severity_suggestion="LOW",
                observation="Single image is insufficient for accident motion analysis; upload a video clip.",
                is_experimental=True,
                model_name=self.model_name,
                processing_time_ms=elapsed_ms,
            )

        p = cv2.cvtColor(resize_for_cpu(prev_frame, 480), cv2.COLOR_BGR2GRAY)
        c = cv2.cvtColor(resize_for_cpu(curr_frame, 480), cv2.COLOR_BGR2GRAY)
        diff = cv2.absdiff(p, c)
        _, thresh = cv2.threshold(diff, 35, 255, cv2.THRESH_BINARY)
        motion_ratio = float(cv2.countNonZero(thresh)) / float(thresh.shape[0] * thresh.shape[1])

        elapsed_ms = int((time.perf_counter() - start) * 1000)
        if motion_ratio >= 0.28:
            conf = min(0.65, round(0.35 + motion_ratio, 4))
            return DetectionResult(
                camera_id=camera_id,
                detection_type="POSSIBLE_ACCIDENT_INDICATOR",
                confidence=conf,
                severity_suggestion="MEDIUM",
                observation="Abrupt scene-wide motion change observed (experimental indicator; requires verification).",
                is_experimental=True,
                model_name=self.model_name,
                processing_time_ms=elapsed_ms,
                metadata={"motion_ratio": round(motion_ratio, 4)},
            )

        return DetectionResult(
            camera_id=camera_id,
            detection_type="NO_ACCIDENT_INDICATOR",
            confidence=0.0,
            severity_suggestion="LOW",
            observation="No abrupt collision-like motion anomaly observed.",
            is_experimental=True,
            model_name=self.model_name,
            processing_time_ms=elapsed_ms,
            metadata={"motion_ratio": round(motion_ratio, 4)},
        )
