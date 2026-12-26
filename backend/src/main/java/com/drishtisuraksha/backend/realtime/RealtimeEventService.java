package com.drishtisuraksha.backend.realtime;

import com.drishtisuraksha.backend.enums.UserRole;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Publishes structured real-time map and notification events over STOMP WebSocket.
 */
@Service
public class RealtimeEventService {

    private final SimpMessagingTemplate messagingTemplate;

    public RealtimeEventService(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void publishMapEvent(String eventType, String incidentCode, Map<String, Object> data) {
        if (messagingTemplate == null) return;
        RealtimeEventDto payload = new RealtimeEventDto(eventType, incidentCode, data);
        messagingTemplate.convertAndSend("/topic/map-updates", payload);
    }

    public void publishRoleNotification(UserRole role, String eventType, String incidentCode, Map<String, Object> data) {
        if (messagingTemplate == null || role == null) return;
        RealtimeEventDto payload = new RealtimeEventDto(eventType, incidentCode, data);
        messagingTemplate.convertAndSend("/topic/notifications/" + role.name(), payload);
    }
}
