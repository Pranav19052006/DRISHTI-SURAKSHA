package com.drishtisuraksha.backend.dto.request;

import com.drishtisuraksha.backend.enums.TeamAvailability;
import jakarta.validation.constraints.NotNull;

public class TeamAvailabilityUpdateRequest {

    @NotNull(message = "Availability status is required")
    private TeamAvailability availabilityStatus;

    public TeamAvailability getAvailabilityStatus() { return availabilityStatus; }
    public void setAvailabilityStatus(TeamAvailability availabilityStatus) { this.availabilityStatus = availabilityStatus; }
}
