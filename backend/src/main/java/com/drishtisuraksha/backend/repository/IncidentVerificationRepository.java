package com.drishtisuraksha.backend.repository;

import com.drishtisuraksha.backend.entity.IncidentVerification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IncidentVerificationRepository extends JpaRepository<IncidentVerification, Long> {
    List<IncidentVerification> findByIncidentIdOrderByVerifiedAtDesc(Long incidentId);
    List<IncidentVerification> findByVerifiedByIdOrderByVerifiedAtDesc(Long userId);
}
