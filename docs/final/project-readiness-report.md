# Project Readiness Audit Report — DRISHTI SURAKSHA

**Audit Date:** 2026-12-24  
**Scope:** Full read-only inspection and verification across `README.md`, `database/`, `backend/`, `frontend/`, `ai-service/`, and `docs/`.

---

## 1. Readiness Classification by Module

| # | Area / Module | Status | Observed Evidence & Notes |
| :- | :--- | :--- | :--- |
| 1 | Required Project Files & Structure | **PASS** | All core files (`README.md`, `.gitignore`, `docker-compose.yml`, `schema.sql`, `sample_data.sql`, `pom.xml`, `application.properties`, 18 HTML pages, `ai-service/app/main.py`, `requirements.txt`) verified present. |
| 2 | Frontend Dependencies & Static Serving | **PASS** | Vanilla HTML5/CSS3/ES6+ with CDN Bootstrap 5, Bootstrap Icons, Chart.js, Leaflet.js, STOMP.js. HTTP `200` verified on `index.html`, `login.html`, `dashboard.html`, and all `15` `pages/*.html`. |
| 3 | Java Backend Compilation & Unit Tests | **PASS** | `mvn clean compile` (`142` main files) and `mvn test` (`24/24` unit tests across 5 suites) passed. |
| 4 | Java Backend Live Startup (`spring-boot:run`) | **FAIL** | Blocked because `DRISHTI_DB_PASSWORD` and `DRISHTI_JWT_SECRET` are unset in the current environment (`DRISHTI_DB_PASSWORD set: False`), preventing `entityManagerFactory` from connecting to MySQL. |
| 5 | MySQL Connection (`drishti_suraksha`) | **FAIL** | `MySQL80` service is `Running` on port `3306`, but `root@localhost` rejects passwordless connections (`Access denied for user 'root'@'localhost' (using password: NO)`). |
| 6 | Database Tables & JPA Entity Compatibility | **NOT TESTED** | `ddl-auto=validate` could not run against your live 33-table `drishti_suraksha` database without `DRISHTI_DB_PASSWORD`. |
| 7 | Python AI Service Startup & Endpoints | **PASS** | Uvicorn started on `127.0.0.1:8000`; `GET /health` returned HTTP `200` (`models_loaded: 4`, `available_modules: ["object","smoke_fire","fall","accident","crowd"]`). `pytest -v` passed `13/13`. |
| 8 | Frontend <-> Backend Live API Integration | **NOT TESTED** | Cannot be tested live while Java backend (`8080`) is not running against MySQL. |
| 9 | Login & Role-Based Permissions (Live HTTP) | **NOT TESTED** | Unit-tested (`JwtAndSecurityUnitTest` 5/5); live HTTP `/api/v1/auth/login` against MySQL not yet executed. |
| 10 | Incident Management, Map, Notifications & Dispatch (Live E2E) | **PARTIALLY WORKING** | All unit tests (`IncidentWorkflowUnitTest` 5/5, `MapAndNotificationUnitTest` 4/4, `AnalyticsAndReportUnitTest` 5/5) passed; live MySQL/browser E2E not yet executed. Secondary endpoints (`system-logs`, `settings`, binary evidence upload) are unimplemented and show honest notices in UI. |

---

## 2. Exact Errors & Recommended Fixes

1. **Error:** `Access denied for user 'root'@'localhost' (using password: NO)` / `Unable to determine Dialect without JDBC metadata` when starting Spring Boot without env vars.
   * **Fix:** Set `$env:DRISHTI_DB_USERNAME="root"`, `$env:DRISHTI_DB_PASSWORD="<your_mysql_password>"`, and `$env:DRISHTI_JWT_SECRET="<at_least_32_char_secret>"` in PowerShell before running `mvn spring-boot:run`.
2. **Error (Potential at Live Startup):** If your existing 33-table `drishti_suraksha` database has `ENUM` or column differences against the 12 JPA entities, `spring.jpa.hibernate.ddl-auto=validate` may fail on startup.
   * **Fix:** Start Spring Boot with the env vars above; if Hibernate reports a specific column mismatch, either align the JPA `@Column(columnDefinition=...)` annotation or temporarily run with `$env:DRISHTI_JPA_DDL_AUTO="none"`.
