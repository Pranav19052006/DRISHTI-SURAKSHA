package com.drishtisuraksha.backend.controller;

import com.drishtisuraksha.backend.dto.request.DispatchCreateRequest;
import com.drishtisuraksha.backend.dto.request.DispatchStatusUpdateRequest;
import com.drishtisuraksha.backend.dto.response.ApiResponse;
import com.drishtisuraksha.backend.dto.response.DispatchResponse;
import com.drishtisuraksha.backend.security.CustomUserDetails;
import com.drishtisuraksha.backend.service.DispatchService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/dispatch")
public class DispatchController {

    private final DispatchService dispatchService;

    public DispatchController(DispatchService dispatchService) {
        this.dispatchService = dispatchService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<DispatchResponse>> createDispatch(@Valid @RequestBody DispatchCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Simulated dispatch request created", dispatchService.createDispatchRequest(request)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<DispatchResponse>>> getAllDispatches(@PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok("Dispatches retrieved successfully", dispatchService.getAllDispatches(pageable)));
    }

    @GetMapping("/my")
    public ResponseEntity<ApiResponse<Page<DispatchResponse>>> getMyDispatches(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Assigned dispatches retrieved successfully",
                dispatchService.getMyDispatches(currentUser, pageable)
        ));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<DispatchResponse>> getDispatchById(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Dispatch retrieved successfully",
                dispatchService.getDispatchByIdForUser(id, currentUser)
        ));
    }

    @PatchMapping("/{id}/approve")
    public ResponseEntity<ApiResponse<DispatchResponse>> approveDispatch(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Simulated dispatch approved", dispatchService.approveDispatch(id)));
    }

    @PatchMapping("/{id}/assign/{teamId}")
    public ResponseEntity<ApiResponse<DispatchResponse>> assignTeam(
            @PathVariable Long id,
            @PathVariable Long teamId
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Simulated response team assigned", dispatchService.assignTeam(id, teamId)));
    }

    @PutMapping("/{id}/assign")
    public ResponseEntity<ApiResponse<DispatchResponse>> assignTeamBody(
            @PathVariable Long id,
            @RequestBody java.util.Map<String, Long> body
    ) {
        Long teamId = body.get("teamId");
        return ResponseEntity.ok(ApiResponse.ok("Simulated response team assigned", dispatchService.assignTeam(id, teamId)));
    }

    @RequestMapping(value = "/{id}/status", method = {RequestMethod.PATCH, RequestMethod.PUT})
    public ResponseEntity<ApiResponse<DispatchResponse>> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody DispatchStatusUpdateRequest request,
            @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "Dispatch status updated",
                dispatchService.updateDispatchStatusForUser(id, request, currentUser)
        ));
    }

    @PatchMapping("/{id}/cancel")
    public ResponseEntity<ApiResponse<DispatchResponse>> cancelDispatch(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Simulated dispatch cancelled", dispatchService.cancelDispatch(id)));
    }
}
