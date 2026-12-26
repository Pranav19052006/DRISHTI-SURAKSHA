package com.drishtisuraksha.backend.dto.response;

import com.drishtisuraksha.backend.entity.Incident;
import com.drishtisuraksha.backend.enums.IncidentSeverity;
import com.drishtisuraksha.backend.enums.IncidentStatus;
import com.drishtisuraksha.backend.enums.IncidentType;

import java.math.BigDecimal;
import java.time.Instant;

public class IncidentResponse {
    private Long id;
    private String incidentCode;
    private Long cameraId;
    private String cameraCode;
    private IncidentType incidentType;
    private String description;
    private IncidentSeverity severity;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private IncidentStatus status;
    private Instant detectedAt;
    private Instant verifiedAt;
    private Instant resolvedAt;
    private Instant createdAt;
    private Instant updatedAt;

    public static IncidentResponse from(Incident incident) {
        IncidentResponse dto = new IncidentResponse();
        dto.id = incident.getId();
        dto.incidentCode = incident.getIncidentCode();
        dto.cameraId = incident.getCamera() != null ? incident.getCamera().getId() : null;
        dto.cameraCode = incident.getCamera() != null ? incident.getCamera().getCameraCode() : "UNASSIGNED";
        dto.incidentType = incident.getIncidentType();
        dto.description = incident.getDescription();
        dto.severity = incident.getSeverity();
        dto.latitude = incident.getLatitude();
        dto.longitude = incident.getLongitude();
        dto.status = incident.getIncidentStatus();
        dto.detectedAt = incident.getDetectedAt();
        dto.verifiedAt = incident.getVerifiedAt();
        dto.resolvedAt = incident.getResolvedAt();
        dto.createdAt = incident.getCreatedAt();
        dto.updatedAt = incident.getUpdatedAt();
        return dto;
    }

    public Long getId() { return id; }
    public String getIncidentCode() { return incidentCode; }
    public Long getCameraId() { return cameraId; }
    public String getCameraCode() { return cameraCode; }
    public IncidentType getIncidentType() { return incidentType; }
    public String getDescription() { return description; }
    public IncidentSeverity getSeverity() { return severity; }
    public BigDecimal getLatitude() { return latitude; }
    public BigDecimal getLongitude() { return longitude; }
    public IncidentStatus getStatus() { return status; }
    public Instant getDetectedAt() { return detectedAt; }
    public Instant getVerifiedAt() { return verifiedAt; }
    public Instant getResolvedAt() { return resolvedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
