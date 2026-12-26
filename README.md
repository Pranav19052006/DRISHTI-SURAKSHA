# DRISHTI SURAKSHA

**AI-Powered Integrated Public Safety & Emergency Response System**  
**Tagline:** *Detect • Alert • Respond • Save Lives.*

---

## 1. Project Introduction & Problem Statement

Public safety monitoring often suffers from fragmented CCTV feeds, delayed manual triage, and uncoordinated response tracking. **DRISHTI SURAKSHA** unifies AI-assisted visual observation, human-in-the-loop incident verification, map-based situational awareness, simulated emergency dispatch, and analytics into a single role-based web platform.

## 2. Objectives & Main Features

- **Role-Based Command Centre (`ADMIN`, `OPERATOR`, `RESPONDER`):** Stateless JWT authentication, BCrypt password hashing, token revocation, and login rate limiting.
- **Python AI Microservice:** FastAPI + OpenCV CPU baselines for object, experimental smoke/fire, fall posture, accident indicator, and crowd density analysis.
- **Human Verification Gate:** AI observations create `PENDING_VERIFICATION` incidents; only authorized operators can verify or mark false alarms before dispatch.
- **Simulated Emergency Dispatch & Responder Console:** Team recommendation, availability checks, and mobile-first responder progress updates (`SIMULATED DISPATCH — DEMONSTRATION ONLY`).
- **Emergency Map & Real-Time Notifications:** Leaflet.js + OpenStreetMap with STOMP WebSocket updates and role-scoped Notification Centre.
- **Analytics & Reports:** Chart.js dashboards, rule-based operational insights, confusion-matrix evaluator, and UTF-8 CSV / OpenPDF exports.

## 3. System Architecture

```mermaid
flowchart LR
    FE["Frontend (HTML5/Bootstrap 5/Leaflet/Chart.js :5500)"] -->|"REST + JWT + STOMP WS"| BE["Java 21 Spring Boot Backend (:8080)"]
    BE -->|"Spring Data JPA"| DB[("MySQL 8: drishti_suraksha")]
    BE -->|"Multipart REST + X-AI-Service-Key"| AI["Python FastAPI + OpenCV AI Service (:8000)"]
```

## 4. Technology Stack

| Layer | Technologies |
| :--- | :--- |
| **Frontend** | HTML5, CSS3, ES6+ JavaScript, Bootstrap 5, Bootstrap Icons, Chart.js, Leaflet.js, STOMP.js |
| **Java Backend** | Java 21 (bytecode target), Spring Boot 3.4.3, Spring Security 6, Spring Data JPA, Spring WebSocket, JJWT 0.12.6, OpenPDF 2.0.3, Maven |
| **Database** | MySQL 8 (InnoDB, `utf8mb4`, UTC timestamps) |
| **AI Service** | Python 3.11.9, FastAPI, Uvicorn, OpenCV 5.1.0, NumPy, Pydantic, HTTPX |

## 5. Folder Structure

```text
DRISHTI-SURAKSHA/
├── frontend/          # 18 HTML pages, 4 CSS files, 18 ES6 JS modules, vercel.json
├── backend/           # Java Spring Boot Maven project + Dockerfile
├── ai-service/        # Python FastAPI + OpenCV microservice + pytest + Dockerfile
├── database/          # schema.sql (12 tables), sample_data.sql, backup-restore-guide.md
├── docs/              # Architecture, API, Security, AI, Analytics, and Final reports
├── docker-compose.yml # Optional container orchestration
└── README.md
```

## 6. Prerequisites & Setup (Windows 10/11)

- **MySQL 8.0** (`MySQL80` service running)
- **Java JDK** (21+ compatible) & **Apache Maven 3.9+**
- **Python 3.11+** & **pip**

### A. MySQL Setup
```powershell
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p -e "source c:/Users/prana/OneDrive/Desktop/pbl/DRISHTI-SURAKSHA/database/schema.sql"
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p -e "source c:/Users/prana/OneDrive/Desktop/pbl/DRISHTI-SURAKSHA/database/sample_data.sql"
```

### B. Running All Services (4 PowerShell Terminals)

**Terminal 1 — MySQL:** Verify `Get-Service MySQL80` is `Running`.

**Terminal 2 — Python AI Service (`http://127.0.0.1:8000`):**
```powershell
cd c:\Users\prana\OneDrive\Desktop\pbl\DRISHTI-SURAKSHA\ai-service
.\venv\Scripts\Activate.ps1
uvicorn app.main:app --reload --host 127.0.0.1 --port 8000
```

**Terminal 3 — Java Backend (`http://localhost:8080`):**
```powershell
$env:DRISHTI_DB_USERNAME = "root"
$env:DRISHTI_DB_PASSWORD = "YOUR_MYSQL_PASSWORD"
$env:DRISHTI_JWT_SECRET  = "ReplaceWithAStrongRandomSecretKeyAtLeast32CharsLong!"
$env:AI_SERVICE_BASE_URL = "http://127.0.0.1:8000"

cd c:\Users\prana\OneDrive\Desktop\pbl\DRISHTI-SURAKSHA\backend
mvn spring-boot:run
```

**Terminal 4 — Frontend (`http://localhost:5500`):**
```powershell
cd c:\Users\prana\OneDrive\Desktop\pbl\DRISHTI-SURAKSHA\frontend
python -m http.server 5500
```

## 7. Testing, Deployment & Known Limitations

- **Java Unit Tests:** `cd backend; mvn test` (`24` tests).
- **Python AI Tests:** `cd ai-service; .\venv\Scripts\pytest.exe -v` (`13` tests).
- **Deployment & Limitations:** See [`docs/final/deployment-guide.md`](docs/final/deployment-guide.md) and [`docs/final/known-limitations.md`](docs/final/known-limitations.md).
