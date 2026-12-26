# MySQL Backup & Restore Guide — DRISHTI SURAKSHA

## 1. Backup (Export)
```powershell
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysqldump.exe" -u root -p --databases drishti_suraksha --routines --triggers --single-transaction > drishti_suraksha_backup.sql
```

## 2. Restore (Import)
```powershell
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p < drishti_suraksha_backup.sql
```

## 3. Verify Tables & Connectivity
```powershell
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p -e "USE drishti_suraksha; SHOW TABLES; SELECT COUNT(*) AS user_count FROM users;"
```
