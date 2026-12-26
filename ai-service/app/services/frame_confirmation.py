"""Repeated-frame confirmation buffer to reduce single-frame false positives."""

from collections import deque
from typing import Deque


class FrameConfirmationBuffer:
    """Requires N positive detections within the last W frames before confirming an observation."""

    def __init__(self, required_hits: int = 3, window_size: int = 5) -> None:
        self.required_hits = required_hits
        self.window_size = window_size
        self._history: dict[str, Deque[bool]] = {}

    def record(self, category: str, detected: bool) -> bool:
        buf = self._history.setdefault(category, deque(maxlen=self.window_size))
        buf.append(detected)
        return sum(1 for hit in buf if hit) >= self.required_hits

    def reset(self) -> None:
        self._history.clear()
