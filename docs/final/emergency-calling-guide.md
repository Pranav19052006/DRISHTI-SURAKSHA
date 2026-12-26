# Emergency Calling & Contact Routing Guide — DRISHTI SURAKSHA

## 1. Emergency Contact Routing
`EmergencyClassificationService` maps incident categories and AI detection types to three contact categories stored in MySQL (`emergency_contacts`):

| Incident / Detection Type | Routed Category |
|---|---|
| `KNIFE_LIKE_OBJECT` / `SUSPECTED_PHYSICAL_ALTERCATION` / `CROWD_DISTURBANCE` / `OTHER` | `POLICE` |
| `FIRE` / `SMOKE` / `FIRE_OR_SMOKE` | `FIRE_SERVICE` |
| `ACCIDENT` / `FALL` / `POSSIBLE_ACCIDENT_INDICATOR` | `AMBULANCE` |

Migration `database/migrations/002_emergency_contacts_and_calls.sql` seeds all three categories with the configured demonstration number `8271934776`.

## 2. Human Verification & Safeguards
- **Verification Gate:** `TelephonyCallService.initiateIncidentCall()` rejects incidents in `DETECTED`, `PENDING_VERIFICATION`, or `FALSE_ALARM` status with HTTP `400`.
- **Duplicate Prevention:** Rejects non-retry requests (`retry=false`) if a call in `INITIATED`, `SIMULATED_SUCCESS`, `RINGING`, or `COMPLETED` already exists for the incident (HTTP `409`).
- **Retry Limit:** Caps outgoing call attempts at **3 attempts per incident**.
- **Audit Logging:** Every call attempt and contact number change is recorded in `emergency_call_logs`, `emergency_contact_history`, and `system_logs`.

## 3. Calling Modes (`application.properties` / Environment Variables)
By default, calling runs in **TEST_MODE** (safe simulation without dialing real phone numbers):
```properties
drishti.calling.enabled=${DRISHTI_CALLING_ENABLED:false}
drishti.calling.mode=${DRISHTI_CALLING_MODE:TEST_MODE}
drishti.calling.twilio.account-sid=${TWILIO_ACCOUNT_SID:}
drishti.calling.twilio.auth-token=${TWILIO_AUTH_TOKEN:}
drishti.calling.twilio.from-number=${TWILIO_FROM_NUMBER:}
```
To enable live Twilio REST API calls, set `DRISHTI_CALLING_ENABLED=true`, `DRISHTI_CALLING_MODE=LIVE_TWILIO`, and provide `TWILIO_ACCOUNT_SID`, `TWILIO_AUTH_TOKEN`, and `TWILIO_FROM_NUMBER` as environment variables (never hardcode them in source files).
