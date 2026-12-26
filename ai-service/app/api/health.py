"""Health, service info, and model status endpoints."""

import sys
from datetime import datetime, timezone
from fastapi import APIRouter
from app.core.config import get_settings
from app.core.constants import ALLOWED_IMAGE_EXTENSIONS, ALLOWED_VIDEO_EXTENSIONS, SUPPORTED_DETECTION_MODULES
from app.services.image_service import get_all_model_statuses

router = APIRouter(tags=["Health & Info"])


@router.get("/health")
def health_check():
    settings = get_settings()
    statuses = get_all_model_statuses()
    return {
        "status": "healthy",
        "service": "drishti-suraksha-ai-service",
        "service_name": settings.service_name,
        "python_version": sys.version.split()[0],
        "models_loaded": sum(1 for m in statuses if m["status"] == "LOADED"),
        "available_modules": list(SUPPORTED_DETECTION_MODULES.keys()),
        "timestamp": datetime.now(timezone.utc).isoformat(),
    }


@router.get("/api/v1/ai/info")
def service_info():
    settings = get_settings()
    return {
        "service_name": settings.service_name,
        "version": settings.version,
        "hardware": {"device": "cpu", "gpu_required": False},
        "available_modules": SUPPORTED_DETECTION_MODULES,
        "models": get_all_model_statuses(),
        "supported_inputs": {
            "images": sorted(ALLOWED_IMAGE_EXTENSIONS),
            "videos": sorted(ALLOWED_VIDEO_EXTENSIONS),
        },
        "human_verification_required": True,
    }


@router.get("/api/v1/ai/models/status")
def models_status():
    return {"models": get_all_model_statuses()}
