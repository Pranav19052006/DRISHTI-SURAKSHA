package com.drishtisuraksha.backend.controller;

import com.drishtisuraksha.backend.dto.response.AlertResponse;
import com.drishtisuraksha.backend.dto.response.ApiResponse;
import com.drishtisuraksha.backend.service.AlertService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/alerts")
public class AlertController {

    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<AlertResponse>>> getAllAlerts(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok("Alerts retrieved successfully", alertService.getAllAlerts(pageable)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<AlertResponse>> getAlertById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Alert retrieved successfully", alertService.getAlertById(id)));
    }

    @PatchMapping("/{id}/acknowledge")
    public ResponseEntity<ApiResponse<AlertResponse>> acknowledgeAlert(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Alert acknowledged successfully", alertService.acknowledgeAlert(id)));
    }
}
