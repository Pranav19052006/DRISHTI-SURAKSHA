"""Frame-sampled video analysis orchestrator with guaranteed temp-file cleanup."""

import time
from typing import List
from app.core.logging_config import logger
from app.models.detection_result import DetectionResult, VideoAnalysisResponse
from app.services.image_service import accident_service, fall_service, object_service, smoke_fire_service
from app.utils.video_utils import cleanup_file, sample_video_frames, save_temp_video


def analyze_video_bytes(
    data: bytes,
    suffix: str,
    sample_fps: float = 2.0,
    camera_id: int | None = None,
) -> VideoAnalysisResponse:
    start = time.perf_counter()
    temp_path = save_temp_video(data, suffix)
    observations: List[DetectionResult] = []
    sampled_count = 0
    total_frames = 0
    fps = 25.0

    try:
        frame_iter, total_frames, fps = sample_video_frames(temp_path, sample_fps=sample_fps)
        prev_frame = None
        for frame_idx, timestamp_sec, frame in frame_iter:
            sampled_count += 1

            sf_res = smoke_fire_service.detect(frame, camera_id=camera_id)
            if sf_res.confidence > 0:
                sf_res.metadata["frame_index"] = frame_idx
                sf_res.metadata["video_timestamp_sec"] = timestamp_sec
                observations.append(sf_res)

            acc_res = accident_service.analyze_frames(prev_frame, frame, camera_id=camera_id)
            if acc_res.detection_type == "POSSIBLE_ACCIDENT_INDICATOR":
                acc_res.metadata["frame_index"] = frame_idx
                acc_res.metadata["video_timestamp_sec"] = timestamp_sec
                observations.append(acc_res)

            fall_res = fall_service.analyze_frame(frame, camera_id=camera_id, is_single_image=False)
            if fall_res.detection_type == "FALL_INDICATOR":
                fall_res.metadata["frame_index"] = frame_idx
                fall_res.metadata["video_timestamp_sec"] = timestamp_sec
                observations.append(fall_res)

            # Sample object count on first frame for baseline context
            if sampled_count == 1:
                obj_res = object_service.detect(frame, camera_id=camera_id)
                obj_res.metadata["frame_index"] = frame_idx
                obj_res.metadata["video_timestamp_sec"] = timestamp_sec
                observations.append(obj_res)

            prev_frame = frame
    finally:
        cleanup_file(temp_path)
        logger.info(f"Video analysis complete; cleaned up temp file. Sampled {sampled_count} frames.")

    elapsed_ms = int((time.perf_counter() - start) * 1000)
    return VideoAnalysisResponse(
        camera_id=camera_id,
        sampled_frames=sampled_count,
        total_frames=total_frames,
        fps=fps,
        processing_time_ms=elapsed_ms,
        observations=observations,
    )
