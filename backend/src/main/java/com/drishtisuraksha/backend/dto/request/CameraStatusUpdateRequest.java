package com.drishtisuraksha.backend.dto.request;

import com.drishtisuraksha.backend.enums.CameraStatus;
import jakarta.validation.constraints.NotNull;

public class CameraStatusUpdateRequest {

    @NotNull(message = "Camera status is required")
    private CameraStatus cameraStatus;

    public CameraStatus getCameraStatus() { return cameraStatus; }
    public void setCameraStatus(CameraStatus cameraStatus) { this.cameraStatus = cameraStatus; }
}
