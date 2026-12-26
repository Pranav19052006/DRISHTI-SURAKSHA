package com.drishtisuraksha.backend.analytics.controller;

import com.drishtisuraksha.backend.analytics.service.AnalyticsService;
import com.drishtisuraksha.backend.analytics.service.ReportExportService;
import com.drishtisuraksha.backend.dto.response.ApiResponse;
import com.drishtisuraksha.backend.dto.response.IncidentResponse;
import com.drishtisuraksha.backend.enums.IncidentSeverity;
import com.drishtisuraksha.backend.enums.IncidentStatus;
import com.drishtisuraksha.backend.enums.IncidentType;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportController {

    private final AnalyticsService analyticsService;
    private final ReportExportService exportService;

    public ReportController(AnalyticsService analyticsService, ReportExportService exportService) {
        this.analyticsService = analyticsService;
        this.exportService = exportService;
    }

    @GetMapping("/incidents")
    public ResponseEntity<ApiResponse<List<IncidentResponse>>> getIncidentReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) IncidentType category,
            @RequestParam(required = false) IncidentSeverity severity,
            @RequestParam(required = false) IncidentStatus status
    ) {
        List<IncidentResponse> rows = analyticsService
                .loadFilteredIncidents(startDate, endDate, category, severity, status)
                .stream()
                .map(IncidentResponse::from)
                .toList();
        return ResponseEntity.ok(ApiResponse.ok("Incident report retrieved", rows));
    }

    @GetMapping("/ai-detections")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getAiReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        return ResponseEntity.ok(ApiResponse.ok("AI detection report retrieved",
                analyticsService.getAiDetectionSummary(startDate, endDate)));
    }

    @GetMapping("/dispatch")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getDispatchReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Dispatch report retrieved",
                analyticsService.getDispatchAndResponseAnalytics(startDate, endDate)));
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> exportReport(
            @RequestParam(defaultValue = "incidents") String reportType,
            @RequestParam(defaultValue = "csv") String format,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) IncidentType category,
            @RequestParam(required = false) IncidentSeverity severity,
            @RequestParam(required = false) IncidentStatus status
    ) {
        if ("pdf".equalsIgnoreCase(format)) {
            byte[] pdf = exportService.exportPdf(reportType, startDate, endDate, category, severity, status);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=drishti-" + reportType + "-report.pdf")
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(pdf);
        }
        byte[] csv = exportService.exportCsv(reportType, startDate, endDate, category, severity, status);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=drishti-" + reportType + "-report.csv")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csv);
    }
}
