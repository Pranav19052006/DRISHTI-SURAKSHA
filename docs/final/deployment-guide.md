# Deployment Guide — DRISHTI SURAKSHA

## 1. Local Windows Deployment (Native Services)
Use the 4-terminal PowerShell workflow documented in the root `README.md` (MySQL 8, Python FastAPI on `8000`, Spring Boot on `8080`, Frontend static server on `5500`).

## 2. Containerized Backend + AI + MySQL (`docker-compose.yml`)
Set required environment variables (`DRISHTI_DB_PASSWORD`, `DRISHTI_JWT_SECRET`, optional `AI_SERVICE_API_KEY`) and run:
```powershell
docker compose up --build -d
```
*(Note: Dockerfiles and `docker-compose.yml` are provided for deployment readiness; Docker execution was not run on this Windows host.)*

## 3. Static Frontend Hosting (`frontend/vercel.json`)
- Deploy `frontend/` to Vercel or any static CDN.
- Set `window.__DRISHTI_API_URL__` (or reverse-proxy `/api/v1` and `/ws` on the same origin) so production never points to `localhost`.
- Enforce HTTPS/TLS, restrict `DRISHTI_CORS_ALLOWED_ORIGINS` to your production domain, and rotate `DRISHTI_JWT_SECRET` (minimum 32+ random bytes).
