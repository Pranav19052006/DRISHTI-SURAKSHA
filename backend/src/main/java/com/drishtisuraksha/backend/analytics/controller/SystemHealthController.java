package com.drishtisuraksha.backend.analytics.controller;

import com.drishtisuraksha.backend.ai.dto.AiServiceStatusDto;
import com.drishtisuraksha.backend.ai.service.AiHealthService;
import com.drishtisuraksha.backend.dto.response.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Administrator-only system health dashboard endpoint.
 * Never exposes passwords, secrets, or stack traces.
 */
@RestController
@RequestMapping("/api/v1/system/health")
public class SystemHealthController {

    private final JdbcTemplate jdbcTemplate;
    private final AiHealthService aiHealthService;

    public SystemHealthController(JdbcTemplate jdbcTemplate, AiHealthService aiHealthService) {
        this.jdbcTemplate = jdbcTemplate;
        this.aiHealthService = aiHealthService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> getSystemHealth() {
        boolean dbOk = false;
        try {
            Integer res = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            dbOk = res != null && res == 1;
        } catch (Exception ignored) {
            dbOk = false;
        }

        AiServiceStatusDto aiStatus = aiHealthService.checkHealth();
        String overall = (dbOk && "AVAILABLE".equals(aiStatus.getAiServiceStatus()))
                ? "HEALTHY"
                : (dbOk ? "DEGRADED" : "UNAVAILABLE");

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("overallStatus", overall);
        data.put("javaBackend", "HEALTHY");
        data.put("mysqlDatabase", dbOk ? "HEALTHY" : "UNAVAILABLE");
        data.put("pythonAiService", aiStatus.getAiServiceStatus());
        data.put("aiModelsLoaded", aiStatus.getModelsLoaded());
        data.put("checkedAt", Instant.now().toString());

        return ResponseEntity.ok(ApiResponse.ok("System health retrieved", data));
    }
}
