package com.drishtisuraksha.backend.ai.controller;

import com.drishtisuraksha.backend.ai.client.PythonAiClient;
import com.drishtisuraksha.backend.ai.dto.AiAnalysisSummaryDto;
import com.drishtisuraksha.backend.ai.dto.AiServiceStatusDto;
import com.drishtisuraksha.backend.ai.service.AiHealthService;
import com.drishtisuraksha.backend.ai.service.AiIntegrationService;
import com.drishtisuraksha.backend.dto.response.ApiResponse;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/ai")
public class AiIntegrationController {

    private final AiHealthService aiHealthService;
    private final AiIntegrationService aiIntegrationService;
    private final PythonAiClient pythonAiClient;

    public AiIntegrationController(
            AiHealthService aiHealthService,
            AiIntegrationService aiIntegrationService,
            PythonAiClient pythonAiClient
    ) {
        this.aiHealthService = aiHealthService;
        this.aiIntegrationService = aiIntegrationService;
        this.pythonAiClient = pythonAiClient;
    }

    @GetMapping("/health")
    public ResponseEntity<ApiResponse<AiServiceStatusDto>> getAiHealth() {
        AiServiceStatusDto status = aiHealthService.checkHealth();
        String msg = "AVAILABLE".equals(status.getAiServiceStatus())
                ? "Python AI service is available"
                : "Python AI service is " + status.getAiServiceStatus();
        return ResponseEntity.ok(ApiResponse.ok(msg, status));
    }

    @GetMapping("/info")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getAiInfo() {
        return ResponseEntity.ok(ApiResponse.ok("AI service info retrieved", aiIntegrationService.getServiceInfo()));
    }

    @GetMapping("/models/status")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getModelsStatus() {
        return ResponseEntity.ok(ApiResponse.ok("AI model statuses retrieved", aiIntegrationService.getModelsStatus()));
    }

    @GetMapping("/modules")
    public ResponseEntity<ApiResponse<Object>> getModules() {
        return ResponseEntity.ok(ApiResponse.ok("AI modules retrieved", aiIntegrationService.getAvailableModules()));
    }

    @PostMapping(value = "/analyze/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<AiAnalysisSummaryDto>> analyzeImage(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "cameraId", required = false) Long cameraId
    ) {
        AiAnalysisSummaryDto summary = aiIntegrationService.analyzeImage(file, cameraId);
        return ResponseEntity.ok(ApiResponse.ok("Image analyzed by Python AI service", summary));
    }

    @PostMapping(value = "/analyze/video", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<AiAnalysisSummaryDto>> analyzeVideo(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "cameraId", required = false) Long cameraId,
            @RequestParam(value = "sampleFps", required = false) Double sampleFps
    ) {
        AiAnalysisSummaryDto summary = aiIntegrationService.analyzeVideo(file, cameraId, sampleFps);
        return ResponseEntity.ok(ApiResponse.ok("Video analyzed by Python AI service", summary));
    }

    @GetMapping("/camera/status")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getMobileCameraStatus() {
        return ResponseEntity.ok(ApiResponse.ok("Mobile camera status retrieved", pythonAiClient.getMobileCameraStatus()));
    }

    @PostMapping("/camera/connect")
    public ResponseEntity<ApiResponse<Map<String, Object>>> connectMobileCamera(
            @RequestBody Map<String, Object> body,
            @RequestHeader(value = "Authorization", required = false) String authHeader
    ) {
        Map<String, Object> payload = new java.util.LinkedHashMap<>(body);
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            payload.put("bearer_token", authHeader.substring(7).trim());
        }
        return ResponseEntity.ok(ApiResponse.ok("Mobile camera connected", pythonAiClient.postMobileCameraAction("/api/v1/ai/camera/connect", payload)));
    }

    @PostMapping("/camera/disconnect")
    public ResponseEntity<ApiResponse<Map<String, Object>>> disconnectMobileCamera() {
        return ResponseEntity.ok(ApiResponse.ok("Mobile camera disconnected", pythonAiClient.postMobileCameraAction("/api/v1/ai/camera/disconnect", Map.of())));
    }

    @PostMapping("/camera/monitoring/start")
    public ResponseEntity<ApiResponse<Map<String, Object>>> startMobileMonitoring() {
        return ResponseEntity.ok(ApiResponse.ok("AI monitoring started", pythonAiClient.postMobileCameraAction("/api/v1/ai/camera/monitoring/start", Map.of())));
    }

    @PostMapping("/camera/monitoring/stop")
    public ResponseEntity<ApiResponse<Map<String, Object>>> stopMobileMonitoring() {
        return ResponseEntity.ok(ApiResponse.ok("AI monitoring stopped", pythonAiClient.postMobileCameraAction("/api/v1/ai/camera/monitoring/stop", Map.of())));
    }
}
