"""Video analysis endpoint (sampled uploaded video clips, not live CCTV streaming)."""

from typing import Optional
from fastapi import APIRouter, Depends, File, Form, UploadFile
from app.api.security import verify_internal_api_key
from app.core.config import get_settings
from app.core.logging_config import logger
from app.services.video_service import analyze_video_bytes
from app.utils.validation import read_and_validate_video

router = APIRouter(
    prefix="/api/v1/ai/detect",
    tags=["Video Analysis"],
    dependencies=[Depends(verify_internal_api_key)],
)


@router.post("/video")
async def detect_video(
    file: UploadFile = File(...),
    camera_id: Optional[int] = Form(default=None),
    sample_fps: Optional[float] = Form(default=None),
):
    settings = get_settings()
    logger.info(f"Video analysis request received (camera_id={camera_id})")
    data, ext = await read_and_validate_video(file, settings.max_video_size_bytes)
    fps_to_use = sample_fps if sample_fps and sample_fps > 0 else settings.video_sample_fps
    result = analyze_video_bytes(data, suffix=ext, sample_fps=fps_to_use, camera_id=camera_id)
    return result.model_dump()
