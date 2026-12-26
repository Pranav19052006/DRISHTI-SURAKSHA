package com.drishtisuraksha.backend.entity;

import com.drishtisuraksha.backend.enums.CameraStatus;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "cameras")
public class Camera {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "camera_name", nullable = false, length = 120)
    private String cameraName;

    @Column(name = "camera_code", nullable = false, unique = true, length = 50)
    private String cameraCode;

    @Column(name = "location_name", nullable = false, length = 200)
    private String locationName;

    @Column(name = "latitude", nullable = false, precision = 10, scale = 7)
    private BigDecimal latitude;

    @Column(name = "longitude", nullable = false, precision = 10, scale = 7)
    private BigDecimal longitude;

    @Column(name = "stream_url", length = 500)
    private String streamUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "camera_status", nullable = false, length = 30)
    private CameraStatus cameraStatus = CameraStatus.ONLINE;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @JsonIgnore
    @OneToMany(mappedBy = "camera", fetch = FetchType.LAZY)
    private List<Incident> incidents = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "camera", fetch = FetchType.LAZY)
    private List<AiDetection> aiDetections = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.cameraStatus == null) {
            this.cameraStatus = CameraStatus.ONLINE;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCameraName() { return cameraName; }
    public void setCameraName(String cameraName) { this.cameraName = cameraName; }
    public String getCameraCode() { return cameraCode; }
    public void setCameraCode(String cameraCode) { this.cameraCode = cameraCode; }
    public String getLocationName() { return locationName; }
    public void setLocationName(String locationName) { this.locationName = locationName; }
    public BigDecimal getLatitude() { return latitude; }
    public void setLatitude(BigDecimal latitude) { this.latitude = latitude; }
    public BigDecimal getLongitude() { return longitude; }
    public void setLongitude(BigDecimal longitude) { this.longitude = longitude; }
    public String getStreamUrl() { return streamUrl; }
    public void setStreamUrl(String streamUrl) { this.streamUrl = streamUrl; }
    public CameraStatus getCameraStatus() { return cameraStatus; }
    public void setCameraStatus(CameraStatus cameraStatus) { this.cameraStatus = cameraStatus; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public List<Incident> getIncidents() { return incidents; }
    public List<AiDetection> getAiDetections() { return aiDetections; }
}
