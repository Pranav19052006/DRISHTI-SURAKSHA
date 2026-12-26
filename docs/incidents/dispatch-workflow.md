# Simulated Dispatch Workflow — DRISHTI SURAKSHA

> **SIMULATED DISPATCH — DEMONSTRATION ONLY:** This module never contacts real police, fire brigade, or ambulance services.

1. Operator opens a `VERIFIED` incident on `pages/dispatch.html`.
2. `TeamMatchingService` (`GET /api/v1/response-teams/recommend/{incidentId}`) suggests `AMBULANCE` (`ACCIDENT`/`FALL`), `FIRE_BRIGADE` (`FIRE`/`SMOKE`), or `POLICE` (`CROWD_DISTURBANCE`/`SUSPECTED_PHYSICAL_ALTERCATION`).
3. `DispatchService` blocks unverified incidents, false alarms, `BUSY`/`OFFLINE` teams, and duplicate active dispatches for the same team.
4. Assigning a team marks it `BUSY`; completing or cancelling returns it to `AVAILABLE`.
