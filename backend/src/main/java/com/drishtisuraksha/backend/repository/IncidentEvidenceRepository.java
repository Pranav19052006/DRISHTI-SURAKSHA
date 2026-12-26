package com.drishtisuraksha.backend.repository;

import com.drishtisuraksha.backend.entity.IncidentEvidence;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IncidentEvidenceRepository extends JpaRepository<IncidentEvidence, Long> {
    List<IncidentEvidence> findByIncidentIdOrderByUploadedAtDesc(Long incidentId);
}
