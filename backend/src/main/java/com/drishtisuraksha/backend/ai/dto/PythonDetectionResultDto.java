package com.drishtisuraksha.backend.ai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.Map;

public class PythonDetectionResultDto {
    @JsonProperty("detection_id")
    private String detectionId;
    @JsonProperty("camera_id")
    private Long cameraId;
    @JsonProperty("detection_type")
    private String detectionType;
    private double confidence;
    @JsonProperty("severity_suggestion")
    private String severitySuggestion;
    private String observation;
    @JsonProperty("is_experimental")
    private boolean experimental;
    @JsonProperty("human_verification_required")
    private boolean humanVerificationRequired;
    @JsonProperty("incident_verified")
    private boolean incidentVerified;
    private String timestamp;
    @JsonProperty("bounding_boxes")
    private List<PythonDetectedObjectDto> boundingBoxes;
    @JsonProperty("model_name")
    private String modelName;
    @JsonProperty("processing_time_ms")
    private int processingTimeMs;
    private Map<String, Object> metadata;

    public String getDetectionId() { return detectionId; }
    public void setDetectionId(String detectionId) { this.detectionId = detectionId; }
    public Long getCameraId() { return cameraId; }
    public void setCameraId(Long cameraId) { this.cameraId = cameraId; }
    public String getDetectionType() { return detectionType; }
    public void setDetectionType(String detectionType) { this.detectionType = detectionType; }
    public double getConfidence() { return confidence; }
    public void setConfidence(double confidence) { this.confidence = confidence; }
    public String getSeveritySuggestion() { return severitySuggestion; }
    public void setSeveritySuggestion(String severitySuggestion) { this.severitySuggestion = severitySuggestion; }
    public String getObservation() { return observation; }
    public void setObservation(String observation) { this.observation = observation; }
    public boolean isExperimental() { return experimental; }
    public void setExperimental(boolean experimental) { this.experimental = experimental; }
    public boolean isHumanVerificationRequired() { return humanVerificationRequired; }
    public void setHumanVerificationRequired(boolean humanVerificationRequired) { this.humanVerificationRequired = humanVerificationRequired; }
    public boolean isIncidentVerified() { return incidentVerified; }
    public void setIncidentVerified(boolean incidentVerified) { this.incidentVerified = incidentVerified; }
    public String getTimestamp() { return timestamp; }
    public void setTimestamp(String timestamp) { this.timestamp = timestamp; }
    public List<PythonDetectedObjectDto> getBoundingBoxes() { return boundingBoxes; }
    public void setBoundingBoxes(List<PythonDetectedObjectDto> boundingBoxes) { this.boundingBoxes = boundingBoxes; }
    public String getModelName() { return modelName; }
    public void setModelName(String modelName) { this.modelName = modelName; }
    public int getProcessingTimeMs() { return processingTimeMs; }
    public void setProcessingTimeMs(int processingTimeMs) { this.processingTimeMs = processingTimeMs; }
    public Map<String, Object> getMetadata() { return metadata; }
    public void setMetadata(Map<String, Object> metadata) { this.metadata = metadata; }
}
