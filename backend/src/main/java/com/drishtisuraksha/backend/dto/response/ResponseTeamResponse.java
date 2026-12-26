package com.drishtisuraksha.backend.dto.response;

import com.drishtisuraksha.backend.entity.ResponseTeam;
import com.drishtisuraksha.backend.enums.TeamAvailability;
import com.drishtisuraksha.backend.enums.TeamType;

import java.math.BigDecimal;
import java.time.Instant;

public class ResponseTeamResponse {
    private Long id;
    private String teamName;
    private TeamType teamType;
    private String contactNumber;
    private TeamAvailability availabilityStatus;
    private BigDecimal currentLatitude;
    private BigDecimal currentLongitude;
    private Instant createdAt;
    private Instant updatedAt;

    public static ResponseTeamResponse from(ResponseTeam team) {
        ResponseTeamResponse dto = new ResponseTeamResponse();
        dto.id = team.getId();
        dto.teamName = team.getTeamName();
        dto.teamType = team.getTeamType();
        dto.contactNumber = team.getContactNumber();
        dto.availabilityStatus = team.getAvailabilityStatus();
        dto.currentLatitude = team.getCurrentLatitude();
        dto.currentLongitude = team.getCurrentLongitude();
        dto.createdAt = team.getCreatedAt();
        dto.updatedAt = team.getUpdatedAt();
        return dto;
    }

    public Long getId() { return id; }
    public String getTeamName() { return teamName; }
    public TeamType getTeamType() { return teamType; }
    public String getContactNumber() { return contactNumber; }
    public TeamAvailability getAvailabilityStatus() { return availabilityStatus; }
    public BigDecimal getCurrentLatitude() { return currentLatitude; }
    public BigDecimal getCurrentLongitude() { return currentLongitude; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
