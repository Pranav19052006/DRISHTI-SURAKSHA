# Incident Lifecycle — DRISHTI SURAKSHA

## States
`DETECTED` -> `PENDING_VERIFICATION` -> `VERIFIED` -> `DISPATCH_REQUESTED` -> `TEAM_ASSIGNED` -> `RESPONSE_IN_PROGRESS` -> `RESOLVED` (or `FALSE_ALARM` after operator review).

## Transition Guards (Enforced in `IncidentService`)
- `DETECTED` / `PENDING_VERIFICATION` cannot jump directly to `DISPATCH_REQUESTED`, `TEAM_ASSIGNED`, `RESPONSE_IN_PROGRESS`, or `RESOLVED`.
- `FALSE_ALARM` incidents cannot transition to any active/dispatch state.
- Every transition writes an append-only record to `response_history`.
