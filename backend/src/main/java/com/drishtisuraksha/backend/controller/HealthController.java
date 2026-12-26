package com.drishtisuraksha.backend.controller;

import com.drishtisuraksha.backend.dto.response.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/health")
public class HealthController {

    private final JdbcTemplate jdbcTemplate;

    public HealthController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> checkHealth() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("application", "drishti-suraksha-backend");

        try {
            Integer result = jdbcTemplate.queryForObject("SELECT 1", Integer.class);
            boolean dbUp = result != null && result == 1;
            data.put("status", dbUp ? "UP" : "DOWN");
            data.put("database", dbUp ? "CONNECTED" : "DISCONNECTED");

            if (dbUp) {
                return ResponseEntity.ok(ApiResponse.ok("Application and database are healthy", data));
            }
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(new ApiResponse<>(false, "Database connectivity check failed", data));
        } catch (Exception ex) {
            data.put("status", "DOWN");
            data.put("database", "UNAVAILABLE");
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(new ApiResponse<>(false, "Database is unavailable", data));
        }
    }
}
