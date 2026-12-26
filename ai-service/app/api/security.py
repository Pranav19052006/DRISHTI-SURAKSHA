"""Optional internal API key guard for service-to-service calls from Java."""

from fastapi import Header, HTTPException
from app.core.config import get_settings


def verify_internal_api_key(x_ai_service_key: str | None = Header(default=None)) -> None:
    expected = get_settings().ai_service_api_key
    if expected and x_ai_service_key != expected:
        raise HTTPException(status_code=401, detail="Invalid or missing internal AI service key.")
