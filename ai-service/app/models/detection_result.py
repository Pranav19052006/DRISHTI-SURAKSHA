"""Standardized Pydantic detection result schemas."""

from datetime import datetime, timezone
from typing import Any, Dict, List, Literal, Optional
from uuid import uuid4
from pydantic import BaseModel, Field, field_validator


class BoundingBox(BaseModel):
    x1: int
    y1: int
    x2: int
    y2: int


class DetectedObject(BaseModel):
    class_name: str
    confidence: float = Field(..., ge=0.0, le=1.0)
    bounding_box: BoundingBox


class DetectionResult(BaseModel):
    detection_id: str = Field(default_factory=lambda: str(uuid4()))
    camera_id: Optional[int] = None
    detection_type: str
    confidence: float = Field(..., ge=0.0, le=1.0)
    severity_suggestion: Literal["LOW", "MEDIUM", "HIGH", "CRITICAL"] = "LOW"
    observation: str
    is_experimental: bool = False
    human_verification_required: Literal[True] = True
    incident_verified: Literal[False] = False
    timestamp: str = Field(default_factory=lambda: datetime.now(timezone.utc).isoformat())
    bounding_boxes: List[DetectedObject] = Field(default_factory=list)
    model_name: str
    processing_time_ms: int = Field(..., ge=0)
    metadata: Dict[str, Any] = Field(default_factory=dict)

    @field_validator("incident_verified")
    @classmethod
    def must_never_auto_verify(cls, v: bool) -> bool:
        if v is not False:
            raise ValueError("AI detections must never set incident_verified=True")
        return False


class VideoAnalysisResponse(BaseModel):
    analysis_id: str = Field(default_factory=lambda: str(uuid4()))
    camera_id: Optional[int] = None
    sampled_frames: int
    total_frames: int
    fps: float
    processing_time_ms: int
    human_verification_required: Literal[True] = True
    incident_verified: Literal[False] = False
    observations: List[DetectionResult] = Field(default_factory=list)
