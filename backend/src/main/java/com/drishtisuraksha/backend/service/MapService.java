package com.drishtisuraksha.backend.service;

import com.drishtisuraksha.backend.dto.response.CameraResponse;
import com.drishtisuraksha.backend.dto.response.DispatchResponse;
import com.drishtisuraksha.backend.dto.response.IncidentResponse;
import com.drishtisuraksha.backend.entity.ResponseTeam;
import com.drishtisuraksha.backend.enums.*;
import com.drishtisuraksha.backend.repository.CameraRepository;
import com.drishtisuraksha.backend.repository.DispatchRequestRepository;
import com.drishtisuraksha.backend.repository.IncidentRepository;
import com.drishtisuraksha.backend.repository.ResponseTeamRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class MapService {

    private final IncidentRepository incidentRepository;
    private final CameraRepository cameraRepository;
    private final ResponseTeamRepository teamRepository;
    private final DispatchRequestRepository dispatchRepository;

    public MapService(
            IncidentRepository incidentRepository,
            CameraRepository cameraRepository,
            ResponseTeamRepository teamRepository,
            DispatchRequestRepository dispatchRepository
    ) {
        this.incidentRepository = incidentRepository;
        this.cameraRepository = cameraRepository;
        this.teamRepository = teamRepository;
        this.dispatchRepository = dispatchRepository;
    }

    @Transactional(readOnly = true)
    public List<IncidentResponse> getMapIncidents(
            boolean includeFalseAlarms,
            IncidentSeverity severity,
            IncidentStatus status,
            IncidentType type
    ) {
        return incidentRepository.findAll(PageRequest.of(0, 200)).getContent().stream()
                .filter(i -> includeFalseAlarms || i.getIncidentStatus() != IncidentStatus.FALSE_ALARM)
                .filter(i -> severity == null || i.getSeverity() == severity)
                .filter(i -> status == null || i.getIncidentStatus() == status)
                .filter(i -> type == null || i.getIncidentType() == type)
                .map(IncidentResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CameraResponse> getMapCameras(CameraStatus status) {
        return cameraRepository.findAll(PageRequest.of(0, 200)).getContent().stream()
                .filter(c -> status == null || c.getCameraStatus() == status)
                .map(CameraResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getMapResponseTeams(TeamType type, TeamAvailability availability) {
        return teamRepository.findAll(PageRequest.of(0, 200)).getContent().stream()
                .filter(t -> type == null || t.getTeamType() == type)
                .filter(t -> availability == null || t.getAvailabilityStatus() == availability)
                .map(this::toMapTeam)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DispatchResponse> getActiveDispatches() {
        return dispatchRepository.findAll(PageRequest.of(0, 200)).getContent().stream()
                .filter(d -> d.getDispatchStatus() != DispatchStatus.COMPLETED
                        && d.getDispatchStatus() != DispatchStatus.CANCELLED)
                .map(DispatchResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getMapOverview() {
        List<IncidentResponse> incidents = getMapIncidents(false, null, null, null);
        List<CameraResponse> cameras = getMapCameras(null);
        List<Map<String, Object>> teams = getMapResponseTeams(null, null);
        List<DispatchResponse> dispatches = getActiveDispatches();

        Map<String, Object> overview = new LinkedHashMap<>();
        overview.put("incidents", incidents);
        overview.put("cameras", cameras);
        overview.put("responseTeams", teams);
        overview.put("activeDispatches", dispatches);
        return overview;
    }

    private Map<String, Object> toMapTeam(ResponseTeam t) {
        boolean hasCoords = t.getCurrentLatitude() != null && t.getCurrentLongitude() != null;
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", t.getId());
        map.put("teamName", t.getTeamName());
        map.put("teamType", t.getTeamType());
        map.put("availabilityStatus", t.getAvailabilityStatus());
        map.put("currentLatitude", t.getCurrentLatitude());
        map.put("currentLongitude", t.getCurrentLongitude());
        map.put("locationSource", hasCoords ? "SIMULATED_DEMONSTRATION" : "UNAVAILABLE");
        map.put("updatedAt", t.getUpdatedAt());
        return map;
    }
}
