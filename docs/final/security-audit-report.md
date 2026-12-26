# Security Audit Report — DRISHTI SURAKSHA

| Control | Implementation | Status |
| :--- | :--- | :--- |
| Password Hashing | `BCryptPasswordEncoder` (`users.password_hash`) | Implemented & Unit Tested |
| JWT Signing & Expiry | HMAC-SHA256 (`DRISHTI_JWT_SECRET`, 900s default) | Implemented & Unit Tested |
| Token Revocation | `TokenRevocationService` (`jti` store on `/auth/logout`) | Implemented & Unit Tested |
| Login Rate Limiting | `LoginRateLimiter` (5 failures / 60s -> HTTP `429`) | Implemented & Unit Tested |
| RBAC & Ownership | `SecurityConfig` + `DispatchService` + `NotificationService` | Implemented & Unit Tested |
| WebSocket Auth | `WebSocketAuthChannelInterceptor` validates JWT on `CONNECT` | Implemented & Unit Tested |
| XSS & SQLi | Safe `textContent` (`createEl`) in JS; Spring Data JPA parameterized queries | Implemented |
| Secrets Management | Env vars (`DRISHTI_DB_PASSWORD`, `DRISHTI_JWT_SECRET`, `AI_SERVICE_API_KEY`) | Implemented |

*Note: Formal external penetration testing has not been performed.*
