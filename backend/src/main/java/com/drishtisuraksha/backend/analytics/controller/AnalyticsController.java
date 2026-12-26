package com.drishtisuraksha.backend.analytics.controller;

import com.drishtisuraksha.backend.analytics.service.AnalyticsService;
import com.drishtisuraksha.backend.analytics.service.InsightService;
import com.drishtisuraksha.backend.dto.response.ApiResponse;
import com.drishtisuraksha.backend.enums.IncidentSeverity;
import com.drishtisuraksha.backend.enums.IncidentType;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;
    private final InsightService insightService;

    public AnalyticsController(AnalyticsService analyticsService, InsightService insightService) {
        this.analyticsService = analyticsService;
        this.insightService = insightService;
    }

    @GetMapping("/overview")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getOverview(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) IncidentType category,
            @RequestParam(required = false) IncidentSeverity severity
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Analytics overview retrieved",
                analyticsService.getOverview(startDate, endDate, category, severity)));
    }

    @GetMapping("/incidents/trends")
    public ResponseEntity<ApiResponse<Map<String, Long>>> getTrends(
            @RequestParam(defaultValue = "7") int days,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) IncidentType category,
            @RequestParam(required = false) IncidentSeverity severity
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Incident trends retrieved",
                analyticsService.getIncidentTrends(days, startDate, endDate, category, severity)));
    }

    @GetMapping("/incidents/categories")
    public ResponseEntity<ApiResponse<Map<String, Long>>> getCategories(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Incident categories retrieved",
                analyticsService.getCategoryDistribution(startDate, endDate)));
    }

    @GetMapping("/incidents/severity")
    public ResponseEntity<ApiResponse<Map<String, Long>>> getSeverity(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Incident severities retrieved",
                analyticsService.getSeverityDistribution(startDate, endDate)));
    }

    @GetMapping("/incidents/status")
    public ResponseEntity<ApiResponse<Map<String, Long>>> getStatus(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Incident statuses retrieved",
                analyticsService.getStatusDistribution(startDate, endDate)));
    }

    @GetMapping("/ai-detections/summary")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getAiSummary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        return ResponseEntity.ok(ApiResponse.ok("AI detection analytics retrieved",
                analyticsService.getAiDetectionSummary(startDate, endDate)));
    }

    @GetMapping("/ai-detections/confidence")
    public ResponseEntity<ApiResponse<Map<String, Long>>> getAiConfidence(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        return ResponseEntity.ok(ApiResponse.ok("AI confidence score distribution retrieved",
                analyticsService.getAiConfidenceDistribution(startDate, endDate)));
    }

    @GetMapping("/false-alarms")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getFalseAlarms(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        return ResponseEntity.ok(ApiResponse.ok("False alarm analytics retrieved",
                analyticsService.getFalseAlarmAnalytics(startDate, endDate)));
    }

    @GetMapping("/verification")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getVerification(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Verification analytics retrieved",
                analyticsService.getVerificationAnalytics(startDate, endDate)));
    }

    @GetMapping("/dispatch")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getDispatch(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Dispatch analytics retrieved",
                analyticsService.getDispatchAndResponseAnalytics(startDate, endDate)));
    }

    @GetMapping("/response-teams")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getTeams() {
        return ResponseEntity.ok(ApiResponse.ok("Response team analytics retrieved",
                analyticsService.getResponseTeamAnalytics()));
    }

    @GetMapping("/cameras")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getCameras() {
        return ResponseEntity.ok(ApiResponse.ok("Camera analytics retrieved",
                analyticsService.getCameraAnalytics()));
    }

    @GetMapping("/insights")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getInsights() {
        return ResponseEntity.ok(ApiResponse.ok("Rule-based operational insights generated",
                insightService.generateOperationalInsights()));
    }

    @PostMapping("/ai-evaluation")
    public ResponseEntity<ApiResponse<Map<String, Object>>> evaluateModel(@RequestBody Map<String, Object> body) {
        long tp = ((Number) body.getOrDefault("tp", 0)).longValue();
        long fp = ((Number) body.getOrDefault("fp", 0)).longValue();
        long tn = ((Number) body.getOrDefault("tn", 0)).longValue();
        long fn = ((Number) body.getOrDefault("fn", 0)).longValue();
        String modelName = String.valueOf(body.getOrDefault("modelName", "experimental-model"));
        String datasetId = String.valueOf(body.getOrDefault("datasetId", "unlabelled"));
        return ResponseEntity.ok(ApiResponse.ok("Experimental AI evaluation computed",
                analyticsService.evaluateConfusionMatrix(tp, fp, tn, fn, modelName, datasetId)));
    }
}
