package com.drishtisuraksha.backend.ai.service;

import com.drishtisuraksha.backend.ai.client.PythonAiClient;
import com.drishtisuraksha.backend.ai.dto.AiServiceStatusDto;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Monitors Python AI service availability with a short failure cooldown
 * to avoid flooding a downed service with repeated health checks.
 */
@Service
public class AiHealthService {

    private static final long FAILURE_COOLDOWN_SECONDS = 10;

    private final PythonAiClient pythonAiClient;
    private volatile Instant lastFailureAt;
    private volatile AiServiceStatusDto cachedStatus;

    public AiHealthService(PythonAiClient pythonAiClient) {
        this.pythonAiClient = pythonAiClient;
    }

    @SuppressWarnings("unchecked")
    public AiServiceStatusDto checkHealth() {
        Instant now = Instant.now();
        if (lastFailureAt != null
                && cachedStatus != null
                && now.isBefore(lastFailureAt.plusSeconds(FAILURE_COOLDOWN_SECONDS))) {
            return cachedStatus;
        }

        AiServiceStatusDto dto = new AiServiceStatusDto();
        dto.setJavaBackendStatus("UP");
        dto.setCheckedAt(now);

        try {
            Map<String, Object> health = pythonAiClient.getHealth();
            lastFailureAt = null;
            String pyStatus = String.valueOf(health.getOrDefault("status", "unknown"));
            dto.setAiServiceStatus("healthy".equalsIgnoreCase(pyStatus) ? "AVAILABLE" : "DEGRADED");
            dto.setPythonVersion(health.get("python_version") != null ? String.valueOf(health.get("python_version")) : null);
            Object loaded = health.get("models_loaded");
            dto.setModelsLoaded(loaded instanceof Number n ? n.intValue() : null);
            Object modules = health.get("available_modules");
            dto.setAvailableModules(modules instanceof List<?> list
                    ? list.stream().map(String::valueOf).toList()
                    : Collections.emptyList());
        } catch (Exception ex) {
            lastFailureAt = now;
            dto.setAiServiceStatus("UNAVAILABLE");
            dto.setAvailableModules(Collections.emptyList());
        }

        cachedStatus = dto;
        return dto;
    }
}
