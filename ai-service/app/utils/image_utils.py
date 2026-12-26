"""Safe OpenCV image decoding and resizing utilities."""

import cv2
import numpy as np
from fastapi import HTTPException


def decode_image_bytes(data: bytes) -> np.ndarray:
    """Safely decode raw image bytes into a BGR OpenCV ndarray."""
    arr = np.frombuffer(data, dtype=np.uint8)
    frame = cv2.imdecode(arr, cv2.IMREAD_COLOR)
    if frame is None or frame.size == 0:
        raise HTTPException(status_code=400, detail="Corrupt or unreadable image file.")
    return frame


def resize_for_cpu(frame: np.ndarray, max_width: int = 960) -> np.ndarray:
    """Resize large frames to keep CPU inference fast and memory-bounded."""
    h, w = frame.shape[:2]
    if w <= max_width:
        return frame
    scale = max_width / float(w)
    new_h = max(1, int(h * scale))
    return cv2.resize(frame, (max_width, new_h), interpolation=cv2.INTER_AREA)
