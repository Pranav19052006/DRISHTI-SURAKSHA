package com.drishtisuraksha.backend.dto.request;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class SimulateLocationRequest {

    @NotNull(message = "Team ID is required")
    private Long teamId;

    private BigDecimal targetLatitude;
    private BigDecimal targetLongitude;

    public Long getTeamId() { return teamId; }
    public void setTeamId(Long teamId) { this.teamId = teamId; }
    public BigDecimal getTargetLatitude() { return targetLatitude; }
    public void setTargetLatitude(BigDecimal targetLatitude) { this.targetLatitude = targetLatitude; }
    public BigDecimal getTargetLongitude() { return targetLongitude; }
    public void setTargetLongitude(BigDecimal targetLongitude) { this.targetLongitude = targetLongitude; }
}
