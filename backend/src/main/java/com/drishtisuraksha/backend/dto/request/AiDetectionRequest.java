package com.drishtisuraksha.backend.dto.request;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

public class AiDetectionRequest {

    @NotNull(message = "Camera ID is required")
    private Long cameraId;

    private Long incidentId;

    @NotBlank(message = "Detection type is required")
    @Size(max = 80)
    private String detectionType;

    @NotBlank(message = "Model name is required")
    @Size(max = 100)
    private String modelName;

    @NotNull(message = "Confidence score is required")
    @DecimalMin(value = "0.0", message = "Confidence score must be >= 0.0")
    @DecimalMax(value = "1.0", message = "Confidence score must be <= 1.0")
    private BigDecimal confidenceScore;

    private Map<String, Object> detectionDetails;

    @Size(max = 500)
    private String evidencePath;

    private Instant detectedAt;

    public Long getCameraId() { return cameraId; }
    public void setCameraId(Long cameraId) { this.cameraId = cameraId; }
    public Long getIncidentId() { return incidentId; }
    public void setIncidentId(Long incidentId) { this.incidentId = incidentId; }
    public String getDetectionType() { return detectionType; }
    public void setDetectionType(String detectionType) { this.detectionType = detectionType; }
    public String getModelName() { return modelName; }
    public void setModelName(String modelName) { this.modelName = modelName; }
    public BigDecimal getConfidenceScore() { return confidenceScore; }
    public void setConfidenceScore(BigDecimal confidenceScore) { this.confidenceScore = confidenceScore; }
    public Map<String, Object> getDetectionDetails() { return detectionDetails; }
    public void setDetectionDetails(Map<String, Object> detectionDetails) { this.detectionDetails = detectionDetails; }
    public String getEvidencePath() { return evidencePath; }
    public void setEvidencePath(String evidencePath) { this.evidencePath = evidencePath; }
    public Instant getDetectedAt() { return detectedAt; }
    public void setDetectedAt(Instant detectedAt) { this.detectedAt = detectedAt; }
}
