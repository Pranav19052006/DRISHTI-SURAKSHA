package com.drishtisuraksha.backend.dto.request;

import com.drishtisuraksha.backend.enums.IncidentSeverity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class IncidentSeverityUpdateRequest {

    @NotNull(message = "Severity is required")
    private IncidentSeverity severity;

    @NotBlank(message = "Reason for severity change is required")
    private String reason;

    private Long updatedByUserId;

    public IncidentSeverity getSeverity() { return severity; }
    public void setSeverity(IncidentSeverity severity) { this.severity = severity; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public Long getUpdatedByUserId() { return updatedByUserId; }
    public void setUpdatedByUserId(Long updatedByUserId) { this.updatedByUserId = updatedByUserId; }
}
