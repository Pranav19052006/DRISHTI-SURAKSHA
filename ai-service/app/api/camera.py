"""FastAPI routes for Android mobile camera connection, MJPEG feed, and AI monitoring."""

from typing import Optional
from fastapi import APIRouter, Depends
from fastapi.responses import StreamingResponse
from pydantic import BaseModel
from app.api.security import verify_internal_api_key
from app.services.mobile_camera_service import mobile_camera_service

router = APIRouter(prefix="/api/v1/ai/camera", tags=["Mobile Camera"])


class CameraConnectRequest(BaseModel):
    stream_url: str
    camera_id: Optional[int] = None
    bearer_token: Optional[str] = None


@router.post("/connect", dependencies=[Depends(verify_internal_api_key)])
def connect_camera(req: CameraConnectRequest):
    return mobile_camera_service.connect(req.stream_url, req.camera_id, req.bearer_token)


@router.post("/disconnect", dependencies=[Depends(verify_internal_api_key)])
def disconnect_camera():
    return mobile_camera_service.disconnect()


@router.post("/monitoring/start", dependencies=[Depends(verify_internal_api_key)])
def start_monitoring():
    return mobile_camera_service.start_monitoring()


@router.post("/monitoring/stop", dependencies=[Depends(verify_internal_api_key)])
def stop_monitoring():
    return mobile_camera_service.stop_monitoring()


@router.get("/status")
def camera_status():
    return mobile_camera_service.get_status()


@router.get("/stream")
def camera_mjpeg_stream():
    return StreamingResponse(
        mobile_camera_service.generate_mjpeg(),
        media_type="multipart/x-mixed-replace; boundary=frame",
    )
