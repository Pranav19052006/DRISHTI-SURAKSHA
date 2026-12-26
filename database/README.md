# Database Documentation — DRISHTI SURAKSHA

## 1. Database Overview

**DRISHTI SURAKSHA** uses **MySQL 8** with the **InnoDB** storage engine and **utf8mb4** (`utf8mb4_unicode_ci`) character encoding to store system users, CCTV cameras, raw AI detections, suspected and verified incidents, operator verification trails, simulated emergency dispatch records, evidence metadata, and audit logs.

* **Database Name:** `drishti_suraksha`
* **Timestamp Convention:** All timestamps are stored in **UTC** using `DATETIME(6)`. The Java JDBC connection enforces `serverTimezone=UTC` and `hibernate.jdbc.time_zone=UTC`.
* **Geographic Coordinates:** Stored as `DECIMAL(10, 7)` for precision compatible with Leaflet.js maps.
* **Security:** Passwords are stored strictly as **BCrypt** hashes. Large video/image files are stored on disk/storage and referenced by path in `incident_evidence`, never as binary BLOBs in MySQL.

---

## 2. Table Descriptions (12 Tables)

| # | Table | Purpose |
| :--- | :--- | :--- |
| 1 | `users` | System users (`ADMIN`, `OPERATOR`, `RESPONDER`) with BCrypt password hashes and account status. |
| 2 | `cameras` | Registered CCTV camera metadata, stream URLs, and fictional demonstration coordinates. |
| 3 | `incidents` | Suspected and human-verified emergency incidents (`DETECTED` -> `VERIFIED` -> `RESOLVED`, etc.). |
| 4 | `ai_detections` | Raw AI observations (confidence `0.0000`–`1.0000`, JSON metadata), kept separate from confirmed incidents. |
| 5 | `emergency_alerts` | System-generated notifications targeted at specific roles for incidents. |
| 6 | `incident_verifications` | Append-only history of operator verification decisions (`VERIFIED`, `FALSE_ALARM`, `NEEDS_REVIEW`). |
| 7 | `response_teams` | Simulated emergency response units (`AMBULANCE`, `FIRE_BRIGADE`, `POLICE`). |
| 8 | `dispatch_requests` | Simulated dispatch assignments linking verified incidents, teams, and requesting operators. |
| 9 | `incident_evidence` | File metadata references (snapshots, clips, documents) linked to incidents. |
| 10 | `response_history` | Chronological audit trail of every incident status transition. |
| 11 | `system_logs` | System-wide audit log for logins, registrations, verifications, and dispatch actions (no secrets). |
| 12 | `system_settings` | Non-secret configurable parameters (AI thresholds, duplicate intervals, upload limits). |

---

## 3. Relationship & Foreign Key Behavior

* **Cameras -> Incidents / AI Detections (`ON DELETE RESTRICT ON UPDATE CASCADE`):** Prevents deleting a camera that has historical incidents or detections.
* **Incidents -> AI Detections (`ON DELETE SET NULL ON UPDATE CASCADE`):** Preserves raw AI observations even if an unlinked/temporary incident record is removed.
* **Incidents -> Alerts / Verifications / Evidence / Response History (`ON DELETE CASCADE ON UPDATE CASCADE`):** Child records belonging exclusively to an incident cascade with it.
* **Incidents / Teams / Users -> Dispatch Requests (`ON DELETE RESTRICT ON UPDATE CASCADE`):** Protects dispatch audit records from accidental deletion.
* **Users -> Logs / History / Settings (`ON DELETE SET NULL ON UPDATE CASCADE`):** Preserves audit history if a user reference is cleared.

---

## 4. Setup & Execution Instructions (Windows PowerShell)

### Step 1: Execute `schema.sql`
Run the schema script in PowerShell (you will be prompted for your MySQL password):
```powershell
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p -e "source c:/Users/prana/OneDrive/Desktop/pbl/DRISHTI-SURAKSHA/database/schema.sql"
```

### Step 2: Execute `sample_data.sql`
Load the demonstration records:
```powershell
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p -e "source c:/Users/prana/OneDrive/Desktop/pbl/DRISHTI-SURAKSHA/database/sample_data.sql"
```

### Development-Only Demonstration Login Credentials
*(For academic testing only — stored as BCrypt hashes in `sample_data.sql`)*:

| Role | Email | Development Password |
| :--- | :--- | :--- |
| `ADMIN` | `admin.demo@drishtisuraksha.local` | `Admin@123` |
| `OPERATOR` | `operator.demo@drishtisuraksha.local` | `Operator@123` |
| `RESPONDER` | `responder.demo@drishtisuraksha.local` | `Responder@123` |

---

## 5. Verifying Tables in MySQL Workbench

1. Open **MySQL Workbench** and connect to your local MySQL 8 instance.
2. In the **Schemas** sidebar, click the refresh icon to see `drishti_suraksha`.
3. Expand `drishti_suraksha` -> **Tables** to verify all 12 tables exist.
4. Open a new SQL tab and run:
   ```sql
   USE drishti_suraksha;
   SHOW TABLES;
   SELECT id, full_name, role, account_status FROM users;
   SELECT id, incident_code, incident_type, severity, incident_status FROM incidents;
   ```

---

## 6. How Java Connects to MySQL

Spring Boot reads connection settings from environment variables defined in `backend/src/main/resources/application.properties`:
* `DRISHTI_DB_URL` (defaults to `jdbc:mysql://localhost:3306/drishti_suraksha?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC`)
* `DRISHTI_DB_USERNAME` (defaults to `root`)
* `DRISHTI_DB_PASSWORD` (no default; must be set in PowerShell)

In Part 2, `spring.jpa.hibernate.ddl-auto=none` ensures Hibernate never alters `schema.sql`. Once JPA entities are added in Part 3, this will be switched to `validate`.

Test connectivity via:
```powershell
$env:DRISHTI_DB_USERNAME="root"
$env:DRISHTI_DB_PASSWORD="your_mysql_password"
cd c:\Users\prana\OneDrive\Desktop\pbl\DRISHTI-SURAKSHA\backend
mvn spring-boot:run
```
Then visit `http://localhost:8080/api/v1/health`.

---

## 7. Common MySQL Connection Errors & Solutions

| Error | Likely Cause | Solution |
| :--- | :--- | :--- |
| `Access denied for user 'root'@'localhost'` | Missing or incorrect `DRISHTI_DB_PASSWORD` | Set `$env:DRISHTI_DB_PASSWORD` in the same PowerShell session before running `mvn spring-boot:run`. |
| `Unknown database 'drishti_suraksha'` | `schema.sql` has not been executed yet | Run `schema.sql` in MySQL Workbench or PowerShell first. |
| `Communications link failure` | `MySQL80` service is stopped | Run `Start-Service MySQL80` in an Administrator PowerShell or start it from Windows Services. |
| `Public Key Retrieval is not allowed` | MySQL 8 `caching_sha2_password` auth | Ensure `allowPublicKeyRetrieval=true` is present in `DRISHTI_DB_URL`. |
