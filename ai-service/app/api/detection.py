"""Image detection endpoints."""

from typing import Optional
from fastapi import APIRouter, Depends, File, Form, UploadFile
from app.api.security import verify_internal_api_key
from app.core.config import get_settings
from app.core.logging_config import logger
from app.services.image_service import analyze_image_bytes
from app.utils.validation import read_and_validate_image

router = APIRouter(
    prefix="/api/v1/ai/detect",
    tags=["Image Detection"],
    dependencies=[Depends(verify_internal_api_key)],
)


@router.post("/image")
async def detect_image(
    file: UploadFile = File(...),
    camera_id: Optional[int] = Form(default=None),
):
    settings = get_settings()
    logger.info(f"Image detection request received (camera_id={camera_id})")
    data = await read_and_validate_image(file, settings.max_image_size_bytes)
    results = analyze_image_bytes(data, detection_type="all", camera_id=camera_id)
    logger.info(f"Image detection completed ({len(results)} module results)")
    return {"results": [r.model_dump() for r in results]}


@router.post("/{detection_type}")
async def detect_by_type(
    detection_type: str,
    file: UploadFile = File(...),
    camera_id: Optional[int] = Form(default=None),
):
    settings = get_settings()
    logger.info(f"Targeted detection '{detection_type}' received (camera_id={camera_id})")
    data = await read_and_validate_image(file, settings.max_image_size_bytes)
    results = analyze_image_bytes(data, detection_type=detection_type, camera_id=camera_id)
    return {"results": [r.model_dump() for r in results]}
