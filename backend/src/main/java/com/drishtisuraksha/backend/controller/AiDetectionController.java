package com.drishtisuraksha.backend.controller;

import com.drishtisuraksha.backend.dto.request.AiDetectionRequest;
import com.drishtisuraksha.backend.dto.response.AiDetectionResponse;
import com.drishtisuraksha.backend.dto.response.ApiResponse;
import com.drishtisuraksha.backend.service.AiDetectionService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/ai/detections")
public class AiDetectionController {

    private final AiDetectionService aiDetectionService;

    public AiDetectionController(AiDetectionService aiDetectionService) {
        this.aiDetectionService = aiDetectionService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<AiDetectionResponse>> recordDetection(@Valid @RequestBody AiDetectionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("AI detection recorded successfully", aiDetectionService.recordDetection(request)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<AiDetectionResponse>>> getAllDetections(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok("AI detections retrieved successfully", aiDetectionService.getAllDetections(pageable)));
    }

    @GetMapping("/camera/{cameraId}")
    public ResponseEntity<ApiResponse<Page<AiDetectionResponse>>> getByCamera(
            @PathVariable Long cameraId,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(ApiResponse.ok("AI detections retrieved successfully", aiDetectionService.getDetectionsByCamera(cameraId, pageable)));
    }

    @GetMapping("/incident/{incidentId}")
    public ResponseEntity<ApiResponse<Page<AiDetectionResponse>>> getByIncident(
            @PathVariable Long incidentId,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(ApiResponse.ok("AI detections retrieved successfully", aiDetectionService.getDetectionsByIncident(incidentId, pageable)));
    }
}
