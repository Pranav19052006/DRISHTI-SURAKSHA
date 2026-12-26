# DRISHTI SURAKSHA — Authentication & Authorization Guide (Part 4)

## 1. Authentication Architecture

DRISHTI SURAKSHA uses **stateless JWT Bearer authentication** built on **Spring Security 6**:

1. Client submits credentials (`POST /api/v1/auth/login`).
2. `AuthService` verifies the password against the BCrypt hash stored in MySQL (`users.password_hash`) and checks that `account_status == ACTIVE`.
3. `JwtService` signs a short-lived JWT access token (default 15 minutes / `900` seconds) containing a unique `jti` (token ID), `sub` (email), `uid`, and `role`.
4. Protected API requests send `Authorization: Bearer <token>`.
5. `JwtAuthenticationFilter` validates the signature, expiry, revocation status (`TokenRevocationService`), and database user status before populating `SecurityContextHolder`.

---

## 2. Password Hashing

- Uses Spring Security's `BCryptPasswordEncoder`.
- Passwords are never stored in plaintext, never logged, and never returned in API responses.
- Registration enforces password strength (minimum 8 characters, at least 1 uppercase, 1 lowercase, and 1 digit) and confirmation matching.

---

## 3. Role Definitions & API Permissions

| Role | Permissions |
| :--- | :--- |
| **ADMIN** | Full user management (`/api/v1/users/**`), camera registration/updates, response team management, incidents, verifications, alerts, dispatches, and dashboard analytics. |
| **OPERATOR** | View cameras, record/view AI detections, view/create incidents, verify/mark false alarm/request review, acknowledge alerts, request/approve/assign simulated dispatches, manage evidence, view dashboard analytics. |
| **RESPONDER** | View own assigned dispatches (`GET /api/v1/dispatch/my`), view specific assigned dispatch (`GET /api/v1/dispatch/{id}` with ownership check), update response progress (`EN_ROUTE`, `ARRIVED`, `COMPLETED`) on assigned dispatches only. |

---

## 4. Token Expiry & Revocation

- **Expiry:** Configurable via `DRISHTI_JWT_EXPIRATION_SECONDS` (default `900` seconds / 15 minutes).
- **Revocation (`POST /api/v1/auth/logout`):** Extracts the token's `jti` and `exp` claims and stores the `jti` in `TokenRevocationService` until expiration. Subsequent requests using a revoked token are rejected with `401 Unauthorized`.

---

## 5. Environment Configuration (Windows PowerShell)

Never commit secrets to Git. Set these environment variables in PowerShell before running the backend:

```powershell
$env:DRISHTI_DB_USERNAME = "root"
$env:DRISHTI_DB_PASSWORD = "YOUR_MYSQL_PASSWORD"
$env:DRISHTI_JWT_SECRET  = "ReplaceWithAStrongRandomSecretKeyAtLeast32CharsLong!"
$env:DRISHTI_JWT_EXPIRATION_SECONDS = "900"
```

---

## 6. Browser Token Handling & Production Recommendations

- **Development (Part 5):** When integrating the frontend, bearer tokens may be held in memory (or `sessionStorage` with care; avoid persistent `localStorage` where possible to limit XSS exposure).
- **Production Recommendation:** Prefer `HttpOnly`, `Secure`, `SameSite=Strict` cookies paired with CSRF protection, HTTPS/TLS termination, and a persistent/distributed revocation store (e.g., Redis) for multi-instance deployments.
