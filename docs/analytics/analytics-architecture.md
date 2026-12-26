# Analytics Architecture — DRISHTI SURAKSHA

- **Backend Package:** `com.drishtisuraksha.backend.analytics` (`AnalyticsService`, `InsightService`, `ReportExportService`, `AnalyticsController`, `ReportController`, `SystemHealthController`).
- **Data Sources:** Existing MySQL tables (`incidents`, `ai_detections`, `incident_verifications`, `dispatch_requests`, `response_teams`, `cameras`, `system_logs`).
- **Key Metrics:**
  - False Alarm Rate = `FALSE_ALARM / (Reviewed Incidents excluding pending) * 100`.
  - Verification Time = `verifiedAt - createdAt` (only for reviewed incidents with valid timestamps).
  - Response & Resolution Durations = `null` (`Unavailable`) when timestamps are absent, never fabricated.
- **Rule-Based Insights:** `InsightService` compares the last 7 days against the previous 7 days using real aggregated counts.
