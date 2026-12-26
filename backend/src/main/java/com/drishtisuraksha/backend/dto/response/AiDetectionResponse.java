package com.drishtisuraksha.backend.dto.response;

import com.drishtisuraksha.backend.entity.AiDetection;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

public class AiDetectionResponse {
    private Long id;
    private Long cameraId;
    private Long incidentId;
    private String detectionType;
    private String modelName;
    private BigDecimal confidenceScore;
    private Map<String, Object> detectionDetails;
    private String evidencePath;
    private Instant detectedAt;
    private Instant createdAt;

    public static AiDetectionResponse from(AiDetection detection) {
        AiDetectionResponse dto = new AiDetectionResponse();
        dto.id = detection.getId();
        dto.cameraId = detection.getCamera().getId();
        dto.incidentId = detection.getIncident() != null ? detection.getIncident().getId() : null;
        dto.detectionType = detection.getDetectionType();
        dto.modelName = detection.getModelName();
        dto.confidenceScore = detection.getConfidenceScore();
        dto.detectionDetails = detection.getDetectionDetails();
        dto.evidencePath = detection.getEvidencePath();
        dto.detectedAt = detection.getDetectedAt();
        dto.createdAt = detection.getCreatedAt();
        return dto;
    }

    public Long getId() { return id; }
    public Long getCameraId() { return cameraId; }
    public Long getIncidentId() { return incidentId; }
    public String getDetectionType() { return detectionType; }
    public String getModelName() { return modelName; }
    public BigDecimal getConfidenceScore() { return confidenceScore; }
    public Map<String, Object> getDetectionDetails() { return detectionDetails; }
    public String getEvidencePath() { return evidencePath; }
    public Instant getDetectedAt() { return detectedAt; }
    public Instant getCreatedAt() { return createdAt; }
}
