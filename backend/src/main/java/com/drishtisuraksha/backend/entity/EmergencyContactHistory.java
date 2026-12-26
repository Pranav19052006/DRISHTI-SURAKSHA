package com.drishtisuraksha.backend.entity;

import com.drishtisuraksha.backend.enums.EmergencyContactCategory;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "emergency_contact_history")
public class EmergencyContactHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "contact_id", nullable = false)
    private EmergencyContact contact;

    @Enumerated(EnumType.STRING)
    @Column(name = "contact_category", nullable = false, length = 30)
    private EmergencyContactCategory contactCategory;

    @Column(name = "previous_number", length = 20)
    private String previousNumber;

    @Column(name = "new_number", nullable = false, length = 20)
    private String newNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updated_by")
    private User updatedBy;

    @Column(name = "updated_at", nullable = false, updatable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        if (this.updatedAt == null) {
            this.updatedAt = Instant.now();
        }
    }

    public Long getId() { return id; }
    public EmergencyContact getContact() { return contact; }
    public void setContact(EmergencyContact contact) { this.contact = contact; }
    public EmergencyContactCategory getContactCategory() { return contactCategory; }
    public void setContactCategory(EmergencyContactCategory contactCategory) { this.contactCategory = contactCategory; }
    public String getPreviousNumber() { return previousNumber; }
    public void setPreviousNumber(String previousNumber) { this.previousNumber = previousNumber; }
    public String getNewNumber() { return newNumber; }
    public void setNewNumber(String newNumber) { this.newNumber = newNumber; }
    public User getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(User updatedBy) { this.updatedBy = updatedBy; }
    public Instant getUpdatedAt() { return updatedAt; }
}
