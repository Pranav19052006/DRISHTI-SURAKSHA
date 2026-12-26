# Notification System — DRISHTI SURAKSHA

- **Storage:** Reuses the existing `emergency_alerts` table in MySQL (`NotificationService`, `NotificationController`).
- **Endpoints (`/api/v1/notifications`):**
  - `GET /api/v1/notifications` (role-scoped paginated list)
  - `GET /api/v1/notifications/unread-count`
  - `PUT /api/v1/notifications/{id}/read`
  - `PUT /api/v1/notifications/read-all`
  - `GET /api/v1/notifications/{id}` (enforces role ownership)
- **Real-Time & Email:** `RealtimeEventService` publishes role-scoped STOMP events to `/topic/notifications/{ROLE}`. `EmailNotificationService` is disabled by default (`drishti.notifications.email.enabled=false`) and never fabricates delivery.
