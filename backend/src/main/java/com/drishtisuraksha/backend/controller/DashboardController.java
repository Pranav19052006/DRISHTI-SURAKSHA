package com.drishtisuraksha.backend.controller;

import com.drishtisuraksha.backend.dto.response.ApiResponse;
import com.drishtisuraksha.backend.dto.response.DashboardSummaryResponse;
import com.drishtisuraksha.backend.dto.response.IncidentResponse;
import com.drishtisuraksha.backend.service.DashboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<DashboardSummaryResponse>> getSummary() {
        return ResponseEntity.ok(ApiResponse.ok("Dashboard summary retrieved", dashboardService.getSummary()));
    }

    @GetMapping("/incidents-by-severity")
    public ResponseEntity<ApiResponse<Map<String, Long>>> getIncidentsBySeverity() {
        return ResponseEntity.ok(ApiResponse.ok("Incidents by severity retrieved", dashboardService.getIncidentsBySeverity()));
    }

    @GetMapping("/incidents-by-type")
    public ResponseEntity<ApiResponse<Map<String, Long>>> getIncidentsByType() {
        return ResponseEntity.ok(ApiResponse.ok("Incidents by type retrieved", dashboardService.getIncidentsByType()));
    }

    @GetMapping("/recent-incidents")
    public ResponseEntity<ApiResponse<List<IncidentResponse>>> getRecentIncidents() {
        return ResponseEntity.ok(ApiResponse.ok("Recent incidents retrieved", dashboardService.getRecentIncidents()));
    }
}
