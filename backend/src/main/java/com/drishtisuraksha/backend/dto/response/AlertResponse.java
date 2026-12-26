package com.drishtisuraksha.backend.dto.response;

import com.drishtisuraksha.backend.entity.EmergencyAlert;
import com.drishtisuraksha.backend.enums.AlertStatus;
import com.drishtisuraksha.backend.enums.UserRole;

import java.time.Instant;

public class AlertResponse {
    private Long id;
    private Long incidentId;
    private String incidentCode;
    private String alertType;
    private String message;
    private UserRole recipientRole;
    private AlertStatus alertStatus;
    private Instant createdAt;
    private Instant acknowledgedAt;

    public static AlertResponse from(EmergencyAlert alert) {
        AlertResponse dto = new AlertResponse();
        dto.id = alert.getId();
        dto.incidentId = alert.getIncident().getId();
        dto.incidentCode = alert.getIncident().getIncidentCode();
        dto.alertType = alert.getAlertType();
        dto.message = alert.getMessage();
        dto.recipientRole = alert.getRecipientRole();
        dto.alertStatus = alert.getAlertStatus();
        dto.createdAt = alert.getCreatedAt();
        dto.acknowledgedAt = alert.getAcknowledgedAt();
        return dto;
    }

    public Long getId() { return id; }
    public Long getIncidentId() { return incidentId; }
    public String getIncidentCode() { return incidentCode; }
    public String getAlertType() { return alertType; }
    public String getMessage() { return message; }
    public UserRole getRecipientRole() { return recipientRole; }
    public AlertStatus getAlertStatus() { return alertStatus; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getAcknowledgedAt() { return acknowledgedAt; }
}
