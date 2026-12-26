package com.drishtisuraksha.backend.controller;

import com.drishtisuraksha.backend.dto.request.ResponseTeamRequest;
import com.drishtisuraksha.backend.dto.request.TeamAvailabilityUpdateRequest;
import com.drishtisuraksha.backend.dto.response.ApiResponse;
import com.drishtisuraksha.backend.dto.response.DispatchResponse;
import com.drishtisuraksha.backend.dto.response.ResponseTeamResponse;
import com.drishtisuraksha.backend.enums.TeamType;
import com.drishtisuraksha.backend.service.ResponseTeamService;
import com.drishtisuraksha.backend.service.TeamMatchingService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/response-teams")
public class ResponseTeamController {

    private final ResponseTeamService teamService;
    private final TeamMatchingService teamMatchingService;

    public ResponseTeamController(ResponseTeamService teamService, TeamMatchingService teamMatchingService) {
        this.teamService = teamService;
        this.teamMatchingService = teamMatchingService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ResponseTeamResponse>> registerTeam(@Valid @RequestBody ResponseTeamRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Response team registered successfully", teamService.registerTeam(request)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<ResponseTeamResponse>>> getAllTeams(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok("Response teams retrieved successfully", teamService.getAllTeams(pageable)));
    }

    @GetMapping("/available")
    public ResponseEntity<ApiResponse<List<ResponseTeamResponse>>> getAvailableTeams(
            @RequestParam(required = false) TeamType type
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Available response teams retrieved", teamService.getAvailableTeams(type)));
    }

    @PatchMapping("/{id}/availability")
    public ResponseEntity<ApiResponse<ResponseTeamResponse>> updateAvailability(
            @PathVariable Long id,
            @Valid @RequestBody TeamAvailabilityUpdateRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Response team availability updated",
                teamService.updateAvailability(id, request.getAvailabilityStatus())
        ));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ResponseTeamResponse>> updateTeam(
            @PathVariable Long id,
            @Valid @RequestBody ResponseTeamRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Response team updated successfully", teamService.updateTeam(id, request)));
    }

    @GetMapping("/{id}/history")
    public ResponseEntity<ApiResponse<Page<DispatchResponse>>> getTeamHistory(
            @PathVariable Long id,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Team assignment history retrieved", teamService.getTeamHistory(id, pageable)));
    }

    @GetMapping("/recommend/{incidentId}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> recommendTeams(@PathVariable Long incidentId) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Recommended simulated response teams retrieved",
                teamMatchingService.recommendTeamsForIncident(incidentId)
        ));
    }
}
