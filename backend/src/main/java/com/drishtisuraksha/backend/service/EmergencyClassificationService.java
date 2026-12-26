package com.drishtisuraksha.backend.service;

import com.drishtisuraksha.backend.entity.EmergencyContact;
import com.drishtisuraksha.backend.entity.Incident;
import com.drishtisuraksha.backend.enums.EmergencyContactCategory;
import com.drishtisuraksha.backend.enums.IncidentType;
import org.springframework.stereotype.Service;

/**
 * Classifies emergency types and routes them to the configured test/emergency contact category.
 */
@Service
public class EmergencyClassificationService {

    private final EmergencyContactService contactService;

    public EmergencyClassificationService(EmergencyContactService contactService) {
        this.contactService = contactService;
    }

    public EmergencyContactCategory routeCategory(IncidentType incidentType) {
        return switch (incidentType) {
            case FIRE, SMOKE -> EmergencyContactCategory.FIRE_SERVICE;
            case ACCIDENT, FALL -> EmergencyContactCategory.AMBULANCE;
            case CROWD_DISTURBANCE, SUSPECTED_PHYSICAL_ALTERCATION, OTHER -> EmergencyContactCategory.POLICE;
        };
    }

    public EmergencyContactCategory routeDetectionType(String detectionType) {
        if (detectionType == null) return EmergencyContactCategory.POLICE;
        return switch (detectionType.toUpperCase()) {
            case "FIRE", "SMOKE", "FIRE_OR_SMOKE" -> EmergencyContactCategory.FIRE_SERVICE;
            case "POSSIBLE_ACCIDENT_INDICATOR", "ROAD_ACCIDENT", "ACCIDENT", "FALL_INDICATOR" ->
                    EmergencyContactCategory.AMBULANCE;
            default -> EmergencyContactCategory.POLICE;
        };
    }

    public EmergencyContact resolveContactForIncident(Incident incident) {
        return contactService.getByCategory(routeCategory(incident.getIncidentType()));
    }
}
