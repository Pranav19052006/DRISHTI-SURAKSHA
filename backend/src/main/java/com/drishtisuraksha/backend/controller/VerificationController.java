package com.drishtisuraksha.backend.controller;

import com.drishtisuraksha.backend.dto.request.VerificationRequest;
import com.drishtisuraksha.backend.dto.response.ApiResponse;
import com.drishtisuraksha.backend.dto.response.VerificationResponse;
import com.drishtisuraksha.backend.service.VerificationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/incidents")
public class VerificationController {

    private final VerificationService verificationService;

    public VerificationController(VerificationService verificationService) {
        this.verificationService = verificationService;
    }

    @PostMapping("/{id}/verify")
    public ResponseEntity<ApiResponse<VerificationResponse>> verifyIncident(
            @PathVariable Long id,
            @Valid @RequestBody VerificationRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Incident verified successfully", verificationService.verifyIncident(id, request)));
    }

    @PostMapping({"/{id}/mark-false-alarm", "/{id}/false-alarm"})
    public ResponseEntity<ApiResponse<VerificationResponse>> markFalseAlarm(
            @PathVariable Long id,
            @Valid @RequestBody VerificationRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Incident marked as false alarm", verificationService.markFalseAlarm(id, request)));
    }

    @PostMapping("/{id}/request-review")
    public ResponseEntity<ApiResponse<VerificationResponse>> requestReview(
            @PathVariable Long id,
            @Valid @RequestBody VerificationRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Incident flagged for further review", verificationService.requestReview(id, request)));
    }
}
