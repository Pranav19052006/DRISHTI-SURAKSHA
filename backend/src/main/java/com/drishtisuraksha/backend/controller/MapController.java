package com.drishtisuraksha.backend.controller;

import com.drishtisuraksha.backend.dto.response.ApiResponse;
import com.drishtisuraksha.backend.dto.response.CameraResponse;
import com.drishtisuraksha.backend.dto.response.DispatchResponse;
import com.drishtisuraksha.backend.dto.response.IncidentResponse;
import com.drishtisuraksha.backend.enums.*;
import com.drishtisuraksha.backend.service.MapService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/map")
public class MapController {

    private final MapService mapService;

    public MapController(MapService mapService) {
        this.mapService = mapService;
    }

    @GetMapping("/incidents")
    public ResponseEntity<ApiResponse<List<IncidentResponse>>> getMapIncidents(
            @RequestParam(defaultValue = "false") boolean includeFalseAlarms,
            @RequestParam(required = false) IncidentSeverity severity,
            @RequestParam(required = false) IncidentStatus status,
            @RequestParam(required = false) IncidentType type
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Map incidents retrieved",
                mapService.getMapIncidents(includeFalseAlarms, severity, status, type)
        ));
    }

    @GetMapping("/cameras")
    public ResponseEntity<ApiResponse<List<CameraResponse>>> getMapCameras(
            @RequestParam(required = false) CameraStatus status
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Map cameras retrieved", mapService.getMapCameras(status)));
    }

    @GetMapping("/response-teams")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getMapTeams(
            @RequestParam(required = false) TeamType type,
            @RequestParam(required = false) TeamAvailability availability
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Map response teams retrieved",
                mapService.getMapResponseTeams(type, availability)
        ));
    }

    @GetMapping("/active-dispatches")
    public ResponseEntity<ApiResponse<List<DispatchResponse>>> getActiveDispatches() {
        return ResponseEntity.ok(ApiResponse.ok("Active dispatches retrieved", mapService.getActiveDispatches()));
    }

    @GetMapping("/overview")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getMapOverview() {
        return ResponseEntity.ok(ApiResponse.ok("Map overview retrieved", mapService.getMapOverview()));
    }
}
