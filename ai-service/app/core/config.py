"""Configuration loader for DRISHTI SURAKSHA AI Detection Service."""

import os
from functools import lru_cache
from dotenv import load_dotenv

load_dotenv()


class Settings:
    """Application settings loaded from environment variables."""

    def __init__(self) -> None:
        self.service_name: str = "DRISHTI SURAKSHA AI Detection Service"
        self.version: str = "0.2.0"
        self.host: str = os.getenv("AI_SERVICE_HOST", "127.0.0.1")
        self.port: int = int(os.getenv("AI_SERVICE_PORT", "8000"))
        self.java_backend_url: str = os.getenv("JAVA_BACKEND_URL", "http://localhost:8080/api/v1")
        self.ai_service_api_key: str = os.getenv("AI_SERVICE_API_KEY", "")
        self.max_image_size_bytes: int = int(os.getenv("MAX_IMAGE_SIZE_MB", "10")) * 1024 * 1024
        self.max_video_size_bytes: int = int(os.getenv("MAX_VIDEO_SIZE_MB", "50")) * 1024 * 1024
        self.video_sample_fps: float = float(os.getenv("VIDEO_SAMPLE_FPS", "2"))
        self.object_confidence_threshold: float = float(os.getenv("OBJECT_CONFIDENCE_THRESHOLD", "0.45"))
        self.model_dir: str = os.getenv("MODEL_DIR", "./models")
        self.backend_timeout_seconds: float = float(os.getenv("BACKEND_TIMEOUT_SECONDS", "5.0"))


@lru_cache()
def get_settings() -> Settings:
    return Settings()
