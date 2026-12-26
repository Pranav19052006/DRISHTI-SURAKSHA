# Incident Verification Workflow — DRISHTI SURAKSHA

- Only `ADMIN` and `OPERATOR` can verify incidents, mark false alarms, or request further review (`POST /api/v1/incidents/{id}/verify`, `/false-alarm`, `/request-review`).
- `RESPONDER` and AI services are blocked from verifying incidents.
- Original AI detections in `ai_detections` are always preserved even when an incident is marked `FALSE_ALARM`.
- Every decision appends to `incident_verifications`, `response_history`, and `system_logs`.
