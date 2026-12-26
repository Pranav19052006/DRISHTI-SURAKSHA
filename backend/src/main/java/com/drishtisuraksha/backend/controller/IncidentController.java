package com.drishtisuraksha.backend.controller;

import com.drishtisuraksha.backend.dto.request.IncidentCreateRequest;
import com.drishtisuraksha.backend.dto.request.IncidentSeverityUpdateRequest;
import com.drishtisuraksha.backend.dto.request.IncidentStatusUpdateRequest;
import com.drishtisuraksha.backend.dto.request.IncidentUpdateRequest;
import com.drishtisuraksha.backend.dto.response.ApiResponse;
import com.drishtisuraksha.backend.dto.response.IncidentResponse;
import com.drishtisuraksha.backend.dto.response.ResponseHistoryResponse;
import com.drishtisuraksha.backend.enums.IncidentSeverity;
import com.drishtisuraksha.backend.enums.IncidentStatus;
import com.drishtisuraksha.backend.enums.IncidentType;
import com.drishtisuraksha.backend.service.IncidentService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/incidents")
public class IncidentController {

    private final IncidentService incidentService;

    public IncidentController(IncidentService incidentService) {
        this.incidentService = incidentService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<IncidentResponse>> createIncident(@Valid @RequestBody IncidentCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Incident created successfully", incidentService.createIncident(request)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<IncidentResponse>>> getAllIncidents(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok("Incidents retrieved successfully", incidentService.getAllIncidents(pageable)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<IncidentResponse>> getIncidentById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Incident retrieved successfully", incidentService.getIncidentById(id)));
    }

    @GetMapping("/code/{incidentCode}")
    public ResponseEntity<ApiResponse<IncidentResponse>> getIncidentByCode(@PathVariable String incidentCode) {
        return ResponseEntity.ok(ApiResponse.ok("Incident retrieved successfully", incidentService.getIncidentByCode(incidentCode)));
    }

    @GetMapping("/recent")
    public ResponseEntity<ApiResponse<List<IncidentResponse>>> getRecentIncidents() {
        return ResponseEntity.ok(ApiResponse.ok("Recent incidents retrieved successfully", incidentService.getRecentIncidents()));
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<ApiResponse<Page<IncidentResponse>>> getByStatus(
            @PathVariable IncidentStatus status,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Incidents retrieved successfully", incidentService.getIncidentsByStatus(status, pageable)));
    }

    @GetMapping("/severity/{severity}")
    public ResponseEntity<ApiResponse<Page<IncidentResponse>>> getBySeverity(
            @PathVariable IncidentSeverity severity,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Incidents retrieved successfully", incidentService.getIncidentsBySeverity(severity, pageable)));
    }

    @GetMapping("/type/{type}")
    public ResponseEntity<ApiResponse<Page<IncidentResponse>>> getByType(
            @PathVariable IncidentType type,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Incidents retrieved successfully", incidentService.getIncidentsByType(type, pageable)));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<IncidentResponse>> updateIncidentStatus(
            @PathVariable Long id,
            @Valid @RequestBody IncidentStatusUpdateRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Incident status updated successfully", incidentService.updateIncidentStatus(id, request)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<IncidentResponse>> updateIncident(
            @PathVariable Long id,
            @Valid @RequestBody IncidentUpdateRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Incident updated successfully", incidentService.updateIncidentDetails(id, request)));
    }

    @PutMapping("/{id}/severity")
    public ResponseEntity<ApiResponse<IncidentResponse>> updateSeverity(
            @PathVariable Long id,
            @Valid @RequestBody IncidentSeverityUpdateRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Incident severity updated successfully", incidentService.updateSeverity(id, request)));
    }

    @GetMapping("/{id}/history")
    public ResponseEntity<ApiResponse<List<ResponseHistoryResponse>>> getIncidentHistory(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Incident activity history retrieved", incidentService.getIncidentHistory(id)));
    }
}
