"""Temporary-file video sampling and guaranteed cleanup utilities."""

import os
import tempfile
from typing import Iterator, Tuple
import cv2
import numpy as np
from fastapi import HTTPException


def save_temp_video(data: bytes, suffix: str) -> str:
    fd, temp_path = tempfile.mkstemp(prefix="drishti_vid_", suffix=suffix)
    try:
        with os.fdopen(fd, "wb") as f:
            f.write(data)
        return temp_path
    except Exception:
        cleanup_file(temp_path)
        raise


def cleanup_file(path: str | None) -> None:
    if path and os.path.exists(path):
        try:
            os.remove(path)
        except OSError:
            pass


def sample_video_frames(
    video_path: str, sample_fps: float = 2.0, max_sampled_frames: int = 60
) -> Tuple[Iterator[Tuple[int, float, np.ndarray]], int, float]:
    """Open a video file and yield sampled frames without loading the entire video into RAM."""
    cap = cv2.VideoCapture(video_path)
    if not cap.isOpened():
        cap.release()
        raise HTTPException(status_code=400, detail="Corrupt or unreadable video file.")

    fps = cap.get(cv2.CAP_PROP_FPS) or 25.0
    if fps <= 0:
        fps = 25.0
    total_frames = int(cap.get(cv2.CAP_PROP_FRAME_COUNT) or 0)
    step = max(1, int(round(fps / max(0.2, sample_fps))))

    def _generator() -> Iterator[Tuple[int, float, np.ndarray]]:
        idx = 0
        yielded = 0
        try:
            while yielded < max_sampled_frames:
                ret, frame = cap.read()
                if not ret:
                    break
                if idx % step == 0:
                    yield idx, round(idx / fps, 2), frame
                    yielded += 1
                idx += 1
        finally:
            cap.release()

    return _generator(), total_frames, float(fps)
