package com.drishtisuraksha.backend.service;

import com.drishtisuraksha.backend.dto.request.LocationUpdateRequest;
import com.drishtisuraksha.backend.dto.request.SimulateLocationRequest;
import com.drishtisuraksha.backend.entity.Camera;
import com.drishtisuraksha.backend.entity.Incident;
import com.drishtisuraksha.backend.entity.ResponseTeam;
import com.drishtisuraksha.backend.exception.BadRequestException;
import com.drishtisuraksha.backend.realtime.RealtimeEventService;
import com.drishtisuraksha.backend.repository.ResponseTeamRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class LocationService {

    private final CameraService cameraService;
    private final IncidentService incidentService;
    private final ResponseTeamService teamService;
    private final ResponseTeamRepository teamRepository;
    private final RealtimeEventService realtimeEventService;

    public LocationService(
            CameraService cameraService,
            IncidentService incidentService,
            ResponseTeamService teamService,
            ResponseTeamRepository teamRepository,
            RealtimeEventService realtimeEventService
    ) {
        this.cameraService = cameraService;
        this.incidentService = incidentService;
        this.teamService = teamService;
        this.teamRepository = teamRepository;
        this.realtimeEventService = realtimeEventService;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getEntityLocation(String entityType, Long id) {
        Map<String, Object> result = new LinkedHashMap<>();
        switch (entityType.toLowerCase()) {
            case "camera" -> {
                Camera cam = cameraService.findEntityById(id);
                result.put("entityType", "camera");
                result.put("id", cam.getId());
                result.put("latitude", cam.getLatitude());
                result.put("longitude", cam.getLongitude());
                result.put("locationSource", "CAMERA_REGISTERED_LOCATION");
                result.put("precision", "APPROXIMATE");
                result.put("updatedAt", cam.getUpdatedAt());
            }
            case "incident" -> {
                Incident inc = incidentService.findEntityById(id);
                result.put("entityType", "incident");
                result.put("id", inc.getId());
                result.put("latitude", inc.getLatitude());
                result.put("longitude", inc.getLongitude());
                result.put("locationSource", "CAMERA_REGISTERED_LOCATION");
                result.put("precision", inc.getVerifiedAt() != null ? "VERIFIED" : "APPROXIMATE");
                result.put("updatedAt", inc.getUpdatedAt());
            }
            case "response-team", "team" -> {
                ResponseTeam team = teamService.findEntityById(id);
                boolean hasCoords = team.getCurrentLatitude() != null && team.getCurrentLongitude() != null;
                result.put("entityType", "response-team");
                result.put("id", team.getId());
                result.put("latitude", team.getCurrentLatitude());
                result.put("longitude", team.getCurrentLongitude());
                result.put("locationSource", hasCoords ? "DEMONSTRATION_DATA" : "UNKNOWN");
                result.put("precision", hasCoords ? "SIMULATED" : "UNKNOWN");
                result.put("updatedAt", team.getUpdatedAt());
            }
            default -> throw new BadRequestException("Unsupported entityType: " + entityType);
        }
        return result;
    }

    @Transactional
    public Map<String, Object> updateTeamLocation(Long teamId, LocationUpdateRequest request) {
        ResponseTeam team = teamService.findEntityById(teamId);
        team.setCurrentLatitude(request.getLatitude());
        team.setCurrentLongitude(request.getLongitude());
        ResponseTeam saved = teamRepository.save(team);

        Map<String, Object> payload = Map.of(
                "teamId", saved.getId(),
                "teamName", saved.getTeamName(),
                "latitude", saved.getCurrentLatitude(),
                "longitude", saved.getCurrentLongitude(),
                "locationSource", "SIMULATED_DEMONSTRATION",
                "updatedAt", Instant.now().toString()
        );
        realtimeEventService.publishMapEvent("TEAM_LOCATION_UPDATED", null, payload);
        return payload;
    }

    @Transactional
    public Map<String, Object> simulateTeamMovement(SimulateLocationRequest request) {
        ResponseTeam team = teamService.findEntityById(request.getTeamId());
        BigDecimal currentLat = team.getCurrentLatitude() != null ? team.getCurrentLatitude() : new BigDecimal("28.6139000");
        BigDecimal currentLng = team.getCurrentLongitude() != null ? team.getCurrentLongitude() : new BigDecimal("77.2090000");

        BigDecimal nextLat = request.getTargetLatitude() != null
                ? request.getTargetLatitude()
                : currentLat.add(new BigDecimal("0.0012000"));
        BigDecimal nextLng = request.getTargetLongitude() != null
                ? request.getTargetLongitude()
                : currentLng.add(new BigDecimal("0.0012000"));

        LocationUpdateRequest updateReq = new LocationUpdateRequest();
        updateReq.setLatitude(nextLat);
        updateReq.setLongitude(nextLng);
        return updateTeamLocation(team.getId(), updateReq);
    }
}
