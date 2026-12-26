package com.drishtisuraksha.backend.dto.response;

import com.drishtisuraksha.backend.entity.IncidentVerification;
import com.drishtisuraksha.backend.enums.VerificationStatus;

import java.time.Instant;

public class VerificationResponse {
    private Long id;
    private Long incidentId;
    private String incidentCode;
    private Long verifiedByUserId;
    private String verifiedByName;
    private VerificationStatus verificationStatus;
    private String remarks;
    private Instant verifiedAt;

    public static VerificationResponse from(IncidentVerification v) {
        VerificationResponse dto = new VerificationResponse();
        dto.id = v.getId();
        dto.incidentId = v.getIncident().getId();
        dto.incidentCode = v.getIncident().getIncidentCode();
        dto.verifiedByUserId = v.getVerifiedBy().getId();
        dto.verifiedByName = v.getVerifiedBy().getFullName();
        dto.verificationStatus = v.getVerificationStatus();
        dto.remarks = v.getRemarks();
        dto.verifiedAt = v.getVerifiedAt();
        return dto;
    }

    public Long getId() { return id; }
    public Long getIncidentId() { return incidentId; }
    public String getIncidentCode() { return incidentCode; }
    public Long getVerifiedByUserId() { return verifiedByUserId; }
    public String getVerifiedByName() { return verifiedByName; }
    public VerificationStatus getVerificationStatus() { return verificationStatus; }
    public String getRemarks() { return remarks; }
    public Instant getVerifiedAt() { return verifiedAt; }
}
