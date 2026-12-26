"""File validation helpers for uploaded images and videos."""

import os
from fastapi import HTTPException, UploadFile
from app.core.constants import ALLOWED_IMAGE_EXTENSIONS, ALLOWED_VIDEO_EXTENSIONS


def validate_upload_extension(filename: str | None, allowed_extensions: set[str]) -> str:
    if not filename:
        raise HTTPException(status_code=400, detail="Filename is required.")
    ext = os.path.splitext(filename.lower())[1]
    if ext not in allowed_extensions:
        raise HTTPException(
            status_code=415,
            detail=f"Unsupported file type '{ext}'. Allowed: {sorted(allowed_extensions)}",
        )
    return ext


def validate_file_bytes(data: bytes, max_size_bytes: int, label: str = "File") -> None:
    if not data or len(data) == 0:
        raise HTTPException(status_code=400, detail=f"{label} is empty.")
    if len(data) > max_size_bytes:
        max_mb = round(max_size_bytes / (1024 * 1024), 1)
        raise HTTPException(status_code=413, detail=f"{label} exceeds maximum size of {max_mb} MB.")


async def read_and_validate_image(file: UploadFile, max_size_bytes: int) -> bytes:
    validate_upload_extension(file.filename, ALLOWED_IMAGE_EXTENSIONS)
    data = await file.read()
    validate_file_bytes(data, max_size_bytes, "Image")
    return data


async def read_and_validate_video(file: UploadFile, max_size_bytes: int) -> tuple[bytes, str]:
    ext = validate_upload_extension(file.filename, ALLOWED_VIDEO_EXTENSIONS)
    data = await file.read()
    validate_file_bytes(data, max_size_bytes, "Video")
    return data, ext
