package com.drishtisuraksha.backend.controller;

import com.drishtisuraksha.backend.dto.request.EvidenceCreateRequest;
import com.drishtisuraksha.backend.dto.response.ApiResponse;
import com.drishtisuraksha.backend.dto.response.EvidenceResponse;
import com.drishtisuraksha.backend.service.EvidenceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/incidents")
public class EvidenceController {

    private final EvidenceService evidenceService;

    public EvidenceController(EvidenceService evidenceService) {
        this.evidenceService = evidenceService;
    }

    @PostMapping("/{id}/evidence")
    public ResponseEntity<ApiResponse<EvidenceResponse>> registerEvidence(
            @PathVariable Long id,
            @Valid @RequestBody EvidenceCreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Evidence metadata registered", evidenceService.registerEvidence(id, request)));
    }

    @GetMapping("/{id}/evidence")
    public ResponseEntity<ApiResponse<List<EvidenceResponse>>> getEvidenceByIncident(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Evidence retrieved successfully", evidenceService.getEvidenceByIncident(id)));
    }
}
