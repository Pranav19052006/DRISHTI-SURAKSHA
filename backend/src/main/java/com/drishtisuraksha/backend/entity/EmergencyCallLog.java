package com.drishtisuraksha.backend.entity;

import com.drishtisuraksha.backend.enums.CallStatus;
import com.drishtisuraksha.backend.enums.EmergencyContactCategory;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "emergency_call_logs")
public class EmergencyCallLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "incident_id")
    private Incident incident;

    @Column(name = "emergency_category", nullable = false, length = 60)
    private String emergencyCategory;

    @Enumerated(EnumType.STRING)
    @Column(name = "contact_category", nullable = false, length = 30)
    private EmergencyContactCategory contactCategory;

    @Column(name = "contact_number", nullable = false, length = 20)
    private String contactNumber;

    @Column(name = "call_provider", nullable = false, length = 40)
    private String callProvider;

    @Column(name = "call_mode", nullable = false, length = 20)
    private String callMode = "TEST_MODE";

    @Enumerated(EnumType.STRING)
    @Column(name = "call_status", nullable = false, length = 30)
    private CallStatus callStatus;

    @Column(name = "provider_reference_id", length = 120)
    private String providerReferenceId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "initiated_by")
    private User initiatedBy;

    @Column(name = "attempt_number", nullable = false)
    private int attemptNumber = 1;

    @Column(name = "error_message", length = 500)
    private String errorMessage;

    @Column(name = "attempted_at", nullable = false, updatable = false)
    private Instant attemptedAt;

    @PrePersist
    protected void onCreate() {
        if (this.attemptedAt == null) {
            this.attemptedAt = Instant.now();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Incident getIncident() { return incident; }
    public void setIncident(Incident incident) { this.incident = incident; }
    public String getEmergencyCategory() { return emergencyCategory; }
    public void setEmergencyCategory(String emergencyCategory) { this.emergencyCategory = emergencyCategory; }
    public EmergencyContactCategory getContactCategory() { return contactCategory; }
    public void setContactCategory(EmergencyContactCategory contactCategory) { this.contactCategory = contactCategory; }
    public String getContactNumber() { return contactNumber; }
    public void setContactNumber(String contactNumber) { this.contactNumber = contactNumber; }
    public String getCallProvider() { return callProvider; }
    public void setCallProvider(String callProvider) { this.callProvider = callProvider; }
    public String getCallMode() { return callMode; }
    public void setCallMode(String callMode) { this.callMode = callMode; }
    public CallStatus getCallStatus() { return callStatus; }
    public void setCallStatus(CallStatus callStatus) { this.callStatus = callStatus; }
    public String getProviderReferenceId() { return providerReferenceId; }
    public void setProviderReferenceId(String providerReferenceId) { this.providerReferenceId = providerReferenceId; }
    public User getInitiatedBy() { return initiatedBy; }
    public void setInitiatedBy(User initiatedBy) { this.initiatedBy = initiatedBy; }
    public int getAttemptNumber() { return attemptNumber; }
    public void setAttemptNumber(int attemptNumber) { this.attemptNumber = attemptNumber; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public Instant getAttemptedAt() { return attemptedAt; }
}
