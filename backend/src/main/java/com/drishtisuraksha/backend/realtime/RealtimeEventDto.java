package com.drishtisuraksha.backend.realtime;

import java.time.Instant;
import java.util.Map;

public class RealtimeEventDto {
    private String eventType;
    private String incidentId;
    private Instant timestamp;
    private Map<String, Object> data;

    public RealtimeEventDto(String eventType, String incidentId, Map<String, Object> data) {
        this.eventType = eventType;
        this.incidentId = incidentId;
        this.timestamp = Instant.now();
        this.data = data;
    }

    public String getEventType() { return eventType; }
    public String getIncidentId() { return incidentId; }
    public Instant getTimestamp() { return timestamp; }
    public Map<String, Object> getData() { return data; }
}
