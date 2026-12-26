package com.drishtisuraksha.backend.dto.request;

import com.drishtisuraksha.backend.enums.IncidentSeverity;
import com.drishtisuraksha.backend.enums.IncidentType;
import jakarta.validation.constraints.NotNull;

public class VerificationRequest {

    @NotNull(message = "Verifier user ID is required")
    private Long verifiedByUserId;

    private String remarks;
    private IncidentType confirmedIncidentType;
    private IncidentSeverity finalSeverity;

    public Long getVerifiedByUserId() { return verifiedByUserId; }
    public void setVerifiedByUserId(Long verifiedByUserId) { this.verifiedByUserId = verifiedByUserId; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
    public IncidentType getConfirmedIncidentType() { return confirmedIncidentType; }
    public void setConfirmedIncidentType(IncidentType confirmedIncidentType) { this.confirmedIncidentType = confirmedIncidentType; }
    public IncidentSeverity getFinalSeverity() { return finalSeverity; }
    public void setFinalSeverity(IncidentSeverity finalSeverity) { this.finalSeverity = finalSeverity; }
}
