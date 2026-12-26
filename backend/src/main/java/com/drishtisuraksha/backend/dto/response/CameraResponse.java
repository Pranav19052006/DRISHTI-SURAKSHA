package com.drishtisuraksha.backend.dto.response;

import com.drishtisuraksha.backend.entity.Camera;
import com.drishtisuraksha.backend.enums.CameraStatus;

import java.math.BigDecimal;
import java.time.Instant;

public class CameraResponse {
    private Long id;
    private String cameraName;
    private String cameraCode;
    private String locationName;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private String streamUrl;
    private CameraStatus cameraStatus;
    private Instant createdAt;
    private Instant updatedAt;

    public static CameraResponse from(Camera camera) {
        CameraResponse dto = new CameraResponse();
        dto.id = camera.getId();
        dto.cameraName = camera.getCameraName();
        dto.cameraCode = camera.getCameraCode();
        dto.locationName = camera.getLocationName();
        dto.latitude = camera.getLatitude();
        dto.longitude = camera.getLongitude();
        dto.streamUrl = camera.getStreamUrl();
        dto.cameraStatus = camera.getCameraStatus();
        dto.createdAt = camera.getCreatedAt();
        dto.updatedAt = camera.getUpdatedAt();
        return dto;
    }

    public Long getId() { return id; }
    public String getCameraName() { return cameraName; }
    public String getCameraCode() { return cameraCode; }
    public String getLocationName() { return locationName; }
    public BigDecimal getLatitude() { return latitude; }
    public BigDecimal getLongitude() { return longitude; }
    public String getStreamUrl() { return streamUrl; }
    public CameraStatus getCameraStatus() { return cameraStatus; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
