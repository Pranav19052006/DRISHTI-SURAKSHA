# Responder Workflow — DRISHTI SURAKSHA

- Responders log in and are redirected to `pages/responder-dashboard.html`.
- `GET /api/v1/dispatch/my` returns only dispatches assigned to the responder's unit.
- `DispatchService.enforceResponderOwnership` throws `AccessDeniedException` (`403 Forbidden`) if a responder attempts to view or update another unit's dispatch ID.
- Responders may only transition assigned dispatches to `EN_ROUTE`, `ARRIVED`, or `COMPLETED` with optional progress notes.
