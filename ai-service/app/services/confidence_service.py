"""Maps model confidence scores to advisory severity suggestions."""


def suggest_severity(detection_type: str, confidence: float) -> str:
    if detection_type in {"FIRE", "SMOKE_AND_FIRE"} and confidence >= 0.80:
        return "CRITICAL"
    if confidence >= 0.80:
        return "HIGH"
    if confidence >= 0.55:
        return "MEDIUM"
    return "LOW"
