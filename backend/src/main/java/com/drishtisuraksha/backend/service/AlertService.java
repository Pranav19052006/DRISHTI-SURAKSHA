package com.drishtisuraksha.backend.service;

import com.drishtisuraksha.backend.dto.response.AlertResponse;
import com.drishtisuraksha.backend.entity.EmergencyAlert;
import com.drishtisuraksha.backend.entity.Incident;
import com.drishtisuraksha.backend.enums.AlertStatus;
import com.drishtisuraksha.backend.enums.UserRole;
import com.drishtisuraksha.backend.exception.ResourceNotFoundException;
import com.drishtisuraksha.backend.realtime.RealtimeEventService;
import com.drishtisuraksha.backend.repository.EmergencyAlertRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;

@Service
public class AlertService {

    private final EmergencyAlertRepository alertRepository;
    private RealtimeEventService realtimeEventService;

    public AlertService(EmergencyAlertRepository alertRepository) {
        this.alertRepository = alertRepository;
    }

    @Autowired(required = false)
    public void setRealtimeEventService(RealtimeEventService realtimeEventService) {
        this.realtimeEventService = realtimeEventService;
    }

    @Transactional
    public EmergencyAlert createAlertForIncident(Incident incident, String alertType, String message) {
        EmergencyAlert alert = new EmergencyAlert();
        alert.setIncident(incident);
        alert.setAlertType(alertType);
        alert.setMessage(message);
        alert.setRecipientRole(UserRole.OPERATOR);
        alert.setAlertStatus(AlertStatus.SENT);
        EmergencyAlert saved = alertRepository.save(alert);

        if (realtimeEventService != null) {
            Map<String, Object> data = Map.of(
                    "severity", incident.getSeverity().name(),
                    "status", incident.getIncidentStatus().name(),
                    "alertType", alertType
            );
            realtimeEventService.publishMapEvent("INCIDENT_UPDATED", incident.getIncidentCode(), data);
            realtimeEventService.publishRoleNotification(UserRole.OPERATOR, alertType, incident.getIncidentCode(), data);
        }
        return saved;
    }

    @Transactional(readOnly = true)
    public Page<AlertResponse> getAllAlerts(Pageable pageable) {
        return alertRepository.findAll(pageable).map(AlertResponse::from);
    }

    @Transactional(readOnly = true)
    public AlertResponse getAlertById(Long id) {
        return AlertResponse.from(findEntityById(id));
    }

    @Transactional
    public AlertResponse acknowledgeAlert(Long id) {
        EmergencyAlert alert = findEntityById(id);
        alert.setAlertStatus(AlertStatus.ACKNOWLEDGED);
        alert.setAcknowledgedAt(Instant.now());
        return AlertResponse.from(alertRepository.save(alert));
    }

    private EmergencyAlert findEntityById(Long id) {
        return alertRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Alert not found with id: " + id));
    }
}
