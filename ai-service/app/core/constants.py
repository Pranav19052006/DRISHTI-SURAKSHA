"""Constants for supported detection types, file extensions, and safety rules."""

ALLOWED_IMAGE_EXTENSIONS = {".jpg", ".jpeg", ".png", ".bmp", ".webp"}
ALLOWED_VIDEO_EXTENSIONS = {".mp4", ".avi", ".mov", ".mkv"}

SUPPORTED_DETECTION_MODULES = {
    "object": "General Object / Person Detection (OpenCV)",
    "smoke_fire": "Smoke & Fire Baseline Detection (Experimental)",
    "knife": "Knife-Like Object Detection (Experimental)",
    "fall": "Human Fall Posture Analysis (Experimental)",
    "accident": "Accident Indicator Analysis (Experimental)",
    "crowd": "Crowd Movement & Density Analysis (Experimental)",
}
