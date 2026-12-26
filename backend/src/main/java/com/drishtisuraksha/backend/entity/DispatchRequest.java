package com.drishtisuraksha.backend.entity;

import com.drishtisuraksha.backend.enums.DispatchStatus;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "dispatch_requests")
public class DispatchRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "incident_id", nullable = false)
    private Incident incident;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "team_id", nullable = false)
    private ResponseTeam team;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requested_by", nullable = false)
    private User requestedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "dispatch_status", nullable = false, length = 30)
    private DispatchStatus dispatchStatus = DispatchStatus.REQUESTED;

    @Column(name = "request_time", nullable = false, updatable = false)
    private Instant requestTime;

    @Column(name = "assigned_at")
    private Instant assignedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "dispatch_notes", columnDefinition = "TEXT")
    private String dispatchNotes;

    @PrePersist
    protected void onCreate() {
        if (this.requestTime == null) {
            this.requestTime = Instant.now();
        }
        if (this.dispatchStatus == null) {
            this.dispatchStatus = DispatchStatus.REQUESTED;
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Incident getIncident() { return incident; }
    public void setIncident(Incident incident) { this.incident = incident; }
    public ResponseTeam getTeam() { return team; }
    public void setTeam(ResponseTeam team) { this.team = team; }
    public User getRequestedBy() { return requestedBy; }
    public void setRequestedBy(User requestedBy) { this.requestedBy = requestedBy; }
    public DispatchStatus getDispatchStatus() { return dispatchStatus; }
    public void setDispatchStatus(DispatchStatus dispatchStatus) { this.dispatchStatus = dispatchStatus; }
    public Instant getRequestTime() { return requestTime; }
    public Instant getAssignedAt() { return assignedAt; }
    public void setAssignedAt(Instant assignedAt) { this.assignedAt = assignedAt; }
    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
    public String getDispatchNotes() { return dispatchNotes; }
    public void setDispatchNotes(String dispatchNotes) { this.dispatchNotes = dispatchNotes; }
}
