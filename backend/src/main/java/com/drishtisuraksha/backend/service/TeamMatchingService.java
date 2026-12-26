package com.drishtisuraksha.backend.service;

import com.drishtisuraksha.backend.dto.response.ResponseTeamResponse;
import com.drishtisuraksha.backend.entity.Incident;
import com.drishtisuraksha.backend.enums.IncidentStatus;
import com.drishtisuraksha.backend.enums.IncidentType;
import com.drishtisuraksha.backend.enums.TeamAvailability;
import com.drishtisuraksha.backend.enums.TeamType;
import com.drishtisuraksha.backend.exception.BadRequestException;
import com.drishtisuraksha.backend.repository.ResponseTeamRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Recommends simulated response team categories for verified incidents.
 * Recommendations assist human operators and never auto-dispatch.
 */
@Service
public class TeamMatchingService {

    private final IncidentService incidentService;
    private final ResponseTeamRepository teamRepository;

    public TeamMatchingService(IncidentService incidentService, ResponseTeamRepository teamRepository) {
        this.incidentService = incidentService;
        this.teamRepository = teamRepository;
    }

    public TeamType recommendTeamType(IncidentType incidentType) {
        return switch (incidentType) {
            case ACCIDENT, FALL -> TeamType.AMBULANCE;
            case FIRE, SMOKE -> TeamType.FIRE_BRIGADE;
            case CROWD_DISTURBANCE, SUSPECTED_PHYSICAL_ALTERCATION -> TeamType.POLICE;
            case OTHER -> null;
        };
    }

    @Transactional(readOnly = true)
    public Map<String, Object> recommendTeamsForIncident(Long incidentId) {
        Incident incident = incidentService.findEntityById(incidentId);
        if (incident.getIncidentStatus() == IncidentStatus.DETECTED
                || incident.getIncidentStatus() == IncidentStatus.PENDING_VERIFICATION
                || incident.getIncidentStatus() == IncidentStatus.FALSE_ALARM) {
            throw new BadRequestException("Team recommendation requires a verified incident.");
        }

        TeamType recommendedType = recommendTeamType(incident.getIncidentType());
        List<ResponseTeamResponse> matchingTeams = (recommendedType != null
                ? teamRepository.findByAvailabilityStatusAndTeamType(TeamAvailability.AVAILABLE, recommendedType)
                : teamRepository.findByAvailabilityStatus(TeamAvailability.AVAILABLE))
                .stream()
                .map(ResponseTeamResponse::from)
                .toList();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("incidentId", incident.getId());
        result.put("incidentCode", incident.getIncidentCode());
        result.put("recommendedTeamType", recommendedType != null ? recommendedType.name() : "MANUAL_SELECTION");
        result.put("availableMatchingTeams", matchingTeams);
        return result;
    }
}
