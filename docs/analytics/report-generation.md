# Report Generation — DRISHTI SURAKSHA

- **Endpoint:** `GET /api/v1/reports/export?reportType={incidents|ai-detections|dispatch}&format={csv|pdf}&startDate=...&endDate=...`
- **Formats:**
  - **CSV:** UTF-8 encoded with RFC-4180 quote escaping.
  - **PDF:** Generated server-side with **OpenPDF 2.0.3**, including title, UTC generation timestamp, filter range, demo-data label, and page numbers.
- **Security:** Protected for `ADMIN` and `OPERATOR` roles; every export is audited in `system_logs`.
