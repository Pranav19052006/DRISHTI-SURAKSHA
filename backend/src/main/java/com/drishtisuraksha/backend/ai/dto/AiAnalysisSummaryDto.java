package com.drishtisuraksha.backend.ai.dto;

import java.util.ArrayList;
import java.util.List;

public class AiAnalysisSummaryDto {
    private Long cameraId;
    private int totalObservations;
    private int savedDetections;
    private List<String> associatedIncidentCodes = new ArrayList<>();
    private List<PythonDetectionResultDto> observations = new ArrayList<>();
    private boolean humanVerificationRequired = true;
    private boolean incidentVerified = false;

    public Long getCameraId() { return cameraId; }
    public void setCameraId(Long cameraId) { this.cameraId = cameraId; }
    public int getTotalObservations() { return totalObservations; }
    public void setTotalObservations(int totalObservations) { this.totalObservations = totalObservations; }
    public int getSavedDetections() { return savedDetections; }
    public void setSavedDetections(int savedDetections) { this.savedDetections = savedDetections; }
    public List<String> getAssociatedIncidentCodes() { return associatedIncidentCodes; }
    public void setAssociatedIncidentCodes(List<String> associatedIncidentCodes) { this.associatedIncidentCodes = associatedIncidentCodes; }
    public List<PythonDetectionResultDto> getObservations() { return observations; }
    public void setObservations(List<PythonDetectionResultDto> observations) { this.observations = observations; }
    public boolean isHumanVerificationRequired() { return humanVerificationRequired; }
    public boolean isIncidentVerified() { return incidentVerified; }
}
