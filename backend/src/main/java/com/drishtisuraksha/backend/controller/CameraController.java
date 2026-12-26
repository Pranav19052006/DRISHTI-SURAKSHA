package com.drishtisuraksha.backend.controller;

import com.drishtisuraksha.backend.dto.request.CameraRequest;
import com.drishtisuraksha.backend.dto.request.CameraStatusUpdateRequest;
import com.drishtisuraksha.backend.dto.response.ApiResponse;
import com.drishtisuraksha.backend.dto.response.CameraResponse;
import com.drishtisuraksha.backend.service.CameraService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/cameras")
public class CameraController {

    private final CameraService cameraService;

    public CameraController(CameraService cameraService) {
        this.cameraService = cameraService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CameraResponse>> registerCamera(@Valid @RequestBody CameraRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Camera registered successfully", cameraService.registerCamera(request)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<CameraResponse>>> getAllCameras(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok("Cameras retrieved successfully", cameraService.getAllCameras(pageable)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CameraResponse>> getCameraById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Camera retrieved successfully", cameraService.getCameraById(id)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<CameraResponse>> updateCamera(
            @PathVariable Long id,
            @Valid @RequestBody CameraRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Camera updated successfully", cameraService.updateCamera(id, request)));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<CameraResponse>> updateCameraStatus(
            @PathVariable Long id,
            @Valid @RequestBody CameraStatusUpdateRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Camera status updated successfully",
                cameraService.updateCameraStatus(id, request.getCameraStatus())
        ));
    }
}
