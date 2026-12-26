package com.drishtisuraksha.backend.dto.response;

import com.drishtisuraksha.backend.entity.DispatchRequest;
import com.drishtisuraksha.backend.enums.DispatchStatus;

import java.time.Instant;

public class DispatchResponse {
    private Long id;
    private Long incidentId;
    private String incidentCode;
    private Long teamId;
    private String teamName;
    private Long requestedByUserId;
    private DispatchStatus dispatchStatus;
    private Instant requestTime;
    private Instant assignedAt;
    private Instant completedAt;
    private String dispatchNotes;

    public static DispatchResponse from(DispatchRequest d) {
        DispatchResponse dto = new DispatchResponse();
        dto.id = d.getId();
        dto.incidentId = d.getIncident().getId();
        dto.incidentCode = d.getIncident().getIncidentCode();
        dto.teamId = d.getTeam().getId();
        dto.teamName = d.getTeam().getTeamName();
        dto.requestedByUserId = d.getRequestedBy().getId();
        dto.dispatchStatus = d.getDispatchStatus();
        dto.requestTime = d.getRequestTime();
        dto.assignedAt = d.getAssignedAt();
        dto.completedAt = d.getCompletedAt();
        dto.dispatchNotes = d.getDispatchNotes();
        return dto;
    }

    public Long getId() { return id; }
    public Long getIncidentId() { return incidentId; }
    public String getIncidentCode() { return incidentCode; }
    public Long getTeamId() { return teamId; }
    public String getTeamName() { return teamName; }
    public Long getRequestedByUserId() { return requestedByUserId; }
    public DispatchStatus getDispatchStatus() { return dispatchStatus; }
    public Instant getRequestTime() { return requestTime; }
    public Instant getAssignedAt() { return assignedAt; }
    public Instant getCompletedAt() { return completedAt; }
    public String getDispatchNotes() { return dispatchNotes; }
}
