"""Singleton service registry and single-image detection orchestrator."""

from typing import List
from fastapi import HTTPException
from app.models.detection_result import DetectionResult
from app.services.accident_analysis import AccidentAnalysisService
from app.services.crowd_analysis import CrowdAnalysisService
from app.services.fall_detection import FallDetectionService
from app.services.knife_detection import KnifeDetectionService
from app.services.object_detection import ObjectDetectionService
from app.services.smoke_fire_detection import SmokeFireDetectionService
from app.utils.image_utils import decode_image_bytes

# Singleton CV service instances (reused across requests)
object_service = ObjectDetectionService()
smoke_fire_service = SmokeFireDetectionService()
knife_service = KnifeDetectionService()
fall_service = FallDetectionService(object_service)
accident_service = AccidentAnalysisService()
crowd_service = CrowdAnalysisService(object_service)


def get_all_model_statuses() -> List[dict]:
    return [
        object_service.get_status(),
        smoke_fire_service.get_status(),
        knife_service.get_status(),
        fall_service.get_status(),
        accident_service.get_status(),
        crowd_service.get_status(),
        {
            "module": "external_onnx_yolo",
            "model_name": "configurable-onnx-detector",
            "status": "NOT_LOADED",
            "is_experimental": False,
            "detail": "Optional external weights not placed in models/ directory.",
        },
    ]


def analyze_image_bytes(
    data: bytes, detection_type: str = "all", camera_id: int | None = None
) -> List[DetectionResult]:
    frame = decode_image_bytes(data)
    dtype = detection_type.strip().lower()

    if dtype == "all":
        return [
            object_service.detect(frame, camera_id=camera_id),
            smoke_fire_service.detect(frame, camera_id=camera_id),
        ]
    if dtype == "object":
        return [object_service.detect(frame, camera_id=camera_id)]
    if dtype == "smoke_fire":
        return [smoke_fire_service.detect(frame, camera_id=camera_id)]
    if dtype == "knife":
        return [knife_service.detect(frame, camera_id=camera_id)]
    if dtype == "fall":
        return [fall_service.analyze_frame(frame, camera_id=camera_id, is_single_image=True)]
    if dtype == "accident":
        return [accident_service.analyze_frames(None, frame, camera_id=camera_id)]
    if dtype == "crowd":
        return [crowd_service.analyze(frame, camera_id=camera_id)]

    raise HTTPException(
        status_code=400,
        detail=f"Unsupported detection_type '{detection_type}'. Supported: object, smoke_fire, fall, accident, crowd.",
    )
