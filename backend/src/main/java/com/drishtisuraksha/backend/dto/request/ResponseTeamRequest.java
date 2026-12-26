package com.drishtisuraksha.backend.dto.request;

import com.drishtisuraksha.backend.enums.TeamType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public class ResponseTeamRequest {

    @NotBlank(message = "Team name is required")
    @Size(max = 120)
    private String teamName;

    @NotNull(message = "Team type is required")
    private TeamType teamType;

    @NotBlank(message = "Contact number is required")
    @Size(max = 20)
    private String contactNumber;

    @DecimalMin(value = "-90.0", message = "Latitude must be >= -90")
    @DecimalMax(value = "90.0", message = "Latitude must be <= 90")
    private BigDecimal currentLatitude;

    @DecimalMin(value = "-180.0", message = "Longitude must be >= -180")
    @DecimalMax(value = "180.0", message = "Longitude must be <= 180")
    private BigDecimal currentLongitude;

    public String getTeamName() { return teamName; }
    public void setTeamName(String teamName) { this.teamName = teamName; }
    public TeamType getTeamType() { return teamType; }
    public void setTeamType(TeamType teamType) { this.teamType = teamType; }
    public String getContactNumber() { return contactNumber; }
    public void setContactNumber(String contactNumber) { this.contactNumber = contactNumber; }
    public BigDecimal getCurrentLatitude() { return currentLatitude; }
    public void setCurrentLatitude(BigDecimal currentLatitude) { this.currentLatitude = currentLatitude; }
    public BigDecimal getCurrentLongitude() { return currentLongitude; }
    public void setCurrentLongitude(BigDecimal currentLongitude) { this.currentLongitude = currentLongitude; }
}
