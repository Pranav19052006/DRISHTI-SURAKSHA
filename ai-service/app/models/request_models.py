"""Pydantic request and status models."""

from typing import Literal, Optional
from pydantic import BaseModel


class ModelStatusItem(BaseModel):
    module: str
    model_name: str
    status: Literal["LOADED", "NOT_LOADED", "UNAVAILABLE", "ERROR"]
    is_experimental: bool
    detail: Optional[str] = None
