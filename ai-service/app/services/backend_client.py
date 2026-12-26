"""REST client for forwarding AI detection observations to the Java Spring Boot backend."""

import httpx
from app.core.config import get_settings
from app.core.logging_config import logger
from app.models.detection_result import DetectionResult


class JavaBackendClient:
    """Communicates with Java Spring Boot strictly via REST APIs (never direct MySQL)."""

    def __init__(self) -> None:
        self.settings = get_settings()

    def build_backend_payload(self, result: DetectionResult, evidence_path: str | None = None) -> dict:
        """Build a payload matching Java's AiDetectionRequest DTO."""
        return {
            "cameraId": result.camera_id,
            "incidentId": None,
            "detectionType": result.detection_type,
            "modelName": result.model_name,
            "confidenceScore": result.confidence,
            "detectionDetails": {
                "observation": result.observation,
                "severity_suggestion": result.severity_suggestion,
                "is_experimental": result.is_experimental,
                "human_verification_required": True,
                "incident_verified": False,
                "bounding_boxes": [b.model_dump() for b in result.bounding_boxes],
                **result.metadata,
            },
            "evidencePath": evidence_path,
            "detectedAt": result.timestamp,
        }

    def submit_detection(self, result: DetectionResult, bearer_token: str | None = None) -> dict:
        if result.camera_id is None:
            return {"submitted": False, "reason": "camera_id is required by Java backend."}

        url = f"{self.settings.java_backend_url.rstrip('/')}/ai/detections"
        headers = {"Content-Type": "application/json", "Accept": "application/json"}
        if bearer_token:
            headers["Authorization"] = f"Bearer {bearer_token}"
        elif self.settings.ai_service_api_key:
            headers["X-AI-Service-Key"] = self.settings.ai_service_api_key

        payload = self.build_backend_payload(result)
        try:
            with httpx.Client(timeout=self.settings.backend_timeout_seconds) as client:
                resp = client.post(url, json=payload, headers=headers)
                if resp.status_code in (200, 201):
                    return {"submitted": True, "status_code": resp.status_code}
                logger.warning(f"Java backend rejected detection payload with HTTP {resp.status_code}")
                return {"submitted": False, "status_code": resp.status_code}
        except httpx.RequestError as exc:
            logger.error(f"Failed to reach Java backend: {type(exc).__name__}")
            return {"submitted": False, "reason": "Java backend unavailable"}
