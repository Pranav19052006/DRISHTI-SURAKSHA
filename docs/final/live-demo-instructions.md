# Live Demonstration Instructions — DRISHTI SURAKSHA

## Prerequisites
1. **MySQL 8.0** running with database `drishti_suraksha`.
2. Apply the new Phase 7–10 migration once (non-destructive `CREATE TABLE IF NOT EXISTS` and `INSERT IGNORE`):
   ```powershell
   mysql -u root -p drishti_suraksha < C:\Users\prana\OneDrive\Desktop\pbl\DRISHTI-SURAKSHA\database\migrations\002_emergency_contacts_and_calls.sql
   ```
3. **Environment Variables** in the PowerShell session running the Java backend:
   ```powershell
   $env:DRISHTI_DB_USERNAME="root"
   $env:DRISHTI_DB_PASSWORD="<your-mysql-password>"
   $env:DRISHTI_JWT_SECRET="DrishtiSurakshaDemoJwtSecretKeyMustBeAtLeast32Chars!"
   ```

## Step-by-Step Startup (3 Terminals)

### Terminal 1 — Python AI Detection Service (Port 8000)
```powershell
cd C:\Users\prana\OneDrive\Desktop\pbl\DRISHTI-SURAKSHA\ai-service
.\venv\Scripts\uvicorn.exe app.main:app --host 0.0.0.0 --port 8000
```

### Terminal 2 — Java Spring Boot Backend (Port 8080)
```powershell
cd C:\Users\prana\OneDrive\Desktop\pbl\DRISHTI-SURAKSHA\backend
mvn spring-boot:run
```

### Terminal 3 — Frontend Static Server (Port 5500)
```powershell
cd C:\Users\prana\OneDrive\Desktop\pbl\DRISHTI-SURAKSHA\frontend
python -m http.server 5500
```

## Live Demo Walkthrough
1. Open `http://localhost:5500/login.html` and sign in as `ADMIN` or `OPERATOR`.
2. Open **Emergency Contacts** (`pages/emergency-contacts.html`) as `ADMIN` to verify `POLICE`, `AMBULANCE`, and `FIRE_SERVICE` are configured (default `8271934776`) and run a **Test Call** in `TEST_MODE`.
3. Open **Live Monitoring** (`pages/live-monitoring.html`), enter your Android IP Webcam URL (e.g. `http://<phone-ip>:8080/video`), click **Connect Camera**, then **Start AI Monitoring**.
4. Point the phone camera at a test scene (e.g. fire/smoke video or knife-like object). After 3 confirmed frames within 5 frames, a detection is sent to Java and creates a `PENDING_VERIFICATION` incident.
5. Open **Incident Management** -> select the incident -> review AI observations -> click **Verify Incident** -> click **Initiate Outgoing Call** in the **Emergency Contact & Outgoing Call** card.
