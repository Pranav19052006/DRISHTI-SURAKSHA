package com.drishtisuraksha.backend.controller;

import com.drishtisuraksha.backend.dto.response.ApiResponse;
import com.drishtisuraksha.backend.enums.EmergencyContactCategory;
import com.drishtisuraksha.backend.security.CustomUserDetails;
import com.drishtisuraksha.backend.service.TelephonyCallService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/calls")
public class EmergencyCallController {

    private final TelephonyCallService callService;

    public EmergencyCallController(TelephonyCallService callService) {
        this.callService = callService;
    }

    @GetMapping("/provider-status")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getProviderStatus() {
        return ResponseEntity.ok(ApiResponse.ok("Telephony provider status retrieved", callService.getProviderStatus()));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<Map<String, Object>>>> getAllCalls(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok("Call logs retrieved", callService.getAllCallLogs(pageable)));
    }

    @GetMapping("/incident/{incidentId}")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getCallsForIncident(@PathVariable Long incidentId) {
        return ResponseEntity.ok(ApiResponse.ok("Incident call history retrieved", callService.getCallsForIncident(incidentId)));
    }

    @PostMapping("/incident/{incidentId}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> initiateCall(
            @PathVariable Long incidentId,
            @RequestParam(defaultValue = "false") boolean retry,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Outgoing emergency call processed",
                callService.initiateIncidentCall(incidentId, retry, currentUser)
        ));
    }

    @PostMapping("/test")
    public ResponseEntity<ApiResponse<Map<String, Object>>> simulateTestCall(
            @RequestParam EmergencyContactCategory category,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Simulated test call completed (TEST_MODE)",
                callService.simulateTestCall(category, currentUser)
        ));
    }
}
