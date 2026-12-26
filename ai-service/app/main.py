"""
DRISHTI SURAKSHA - AI Detection Microservice
Part 6: Modular FastAPI application with OpenCV computer vision pipelines.
"""

from fastapi import FastAPI
from app.api.camera import router as camera_router
from app.api.detection import router as detection_router
from app.api.health import router as health_router
from app.api.video import router as video_router
from app.core.config import get_settings

settings = get_settings()

app = FastAPI(
    title=settings.service_name,
    description="AI-Powered Integrated Public Safety & Emergency Response Detection Microservice",
    version=settings.version,
)

app.include_router(health_router)
app.include_router(camera_router)
app.include_router(video_router)
app.include_router(detection_router)


@app.get("/")
def read_root():
    """Root endpoint returning basic service metadata."""
    return {
        "service": "DRISHTI SURAKSHA AI Service",
        "tagline": "Detect • Alert • Respond • Save Lives.",
        "status": "running",
        "version": settings.version,
    }
