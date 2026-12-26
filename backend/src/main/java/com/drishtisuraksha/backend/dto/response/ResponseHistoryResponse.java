package com.drishtisuraksha.backend.dto.response;

import com.drishtisuraksha.backend.entity.ResponseHistory;

import java.time.Instant;

public class ResponseHistoryResponse {
    private Long id;
    private Long incidentId;
    private Long teamId;
    private String teamName;
    private Long updatedByUserId;
    private String updatedByName;
    private String previousStatus;
    private String newStatus;
    private String remarks;
    private Instant updatedAt;

    public static ResponseHistoryResponse from(ResponseHistory h) {
        ResponseHistoryResponse dto = new ResponseHistoryResponse();
        dto.id = h.getId();
        dto.incidentId = h.getIncident().getId();
        dto.teamId = h.getTeam() != null ? h.getTeam().getId() : null;
        dto.teamName = h.getTeam() != null ? h.getTeam().getTeamName() : null;
        dto.updatedByUserId = h.getUpdatedBy() != null ? h.getUpdatedBy().getId() : null;
        dto.updatedByName = h.getUpdatedBy() != null ? h.getUpdatedBy().getFullName() : null;
        dto.previousStatus = h.getPreviousStatus();
        dto.newStatus = h.getNewStatus();
        dto.remarks = h.getRemarks();
        dto.updatedAt = h.getUpdatedAt();
        return dto;
    }

    public Long getId() { return id; }
    public Long getIncidentId() { return incidentId; }
    public Long getTeamId() { return teamId; }
    public String getTeamName() { return teamName; }
    public Long getUpdatedByUserId() { return updatedByUserId; }
    public String getUpdatedByName() { return updatedByName; }
    public String getPreviousStatus() { return previousStatus; }
    public String getNewStatus() { return newStatus; }
    public String getRemarks() { return remarks; }
    public Instant getUpdatedAt() { return updatedAt; }
}
