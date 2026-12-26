package com.drishtisuraksha.backend.controller;

import com.drishtisuraksha.backend.dto.request.LocationUpdateRequest;
import com.drishtisuraksha.backend.dto.request.SimulateLocationRequest;
import com.drishtisuraksha.backend.dto.response.ApiResponse;
import com.drishtisuraksha.backend.enums.EmergencyContactCategory;
import com.drishtisuraksha.backend.service.GoogleMapsNearbyService;
import com.drishtisuraksha.backend.service.LocationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/locations")
public class LocationController {

    private final LocationService locationService;
    private final GoogleMapsNearbyService googleMapsNearbyService;

    public LocationController(LocationService locationService, GoogleMapsNearbyService googleMapsNearbyService) {
        this.locationService = locationService;
        this.googleMapsNearbyService = googleMapsNearbyService;
    }

    @GetMapping("/nearby")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getNearbyEmergencyServices(
            @RequestParam BigDecimal latitude,
            @RequestParam BigDecimal longitude,
            @RequestParam(defaultValue = "POLICE") EmergencyContactCategory category,
            @RequestParam(defaultValue = "5000") int radius
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Nearby emergency services retrieved",
                googleMapsNearbyService.findNearbyEmergencyServices(latitude, longitude, category, radius)
        ));
    }

    @GetMapping("/{entityType}/{id}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getLocation(
            @PathVariable String entityType,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Location retrieved", locationService.getEntityLocation(entityType, id)));
    }

    @PutMapping("/response-teams/{id}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> updateTeamLocation(
            @PathVariable Long id,
            @Valid @RequestBody LocationUpdateRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Simulated response team location updated",
                locationService.updateTeamLocation(id, request)
        ));
    }

    @PostMapping("/simulate")
    public ResponseEntity<ApiResponse<Map<String, Object>>> simulateMovement(
            @Valid @RequestBody SimulateLocationRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Simulated team movement recorded (DEMONSTRATION MODE)",
                locationService.simulateTeamMovement(request)
        ));
    }
}
