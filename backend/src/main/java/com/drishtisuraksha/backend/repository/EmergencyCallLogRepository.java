package com.drishtisuraksha.backend.repository;

import com.drishtisuraksha.backend.entity.EmergencyCallLog;
import com.drishtisuraksha.backend.enums.CallStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EmergencyCallLogRepository extends JpaRepository<EmergencyCallLog, Long> {
    List<EmergencyCallLog> findByIncidentIdOrderByAttemptedAtDesc(Long incidentId);
    Page<EmergencyCallLog> findAllByOrderByAttemptedAtDesc(Pageable pageable);
    boolean existsByIncidentIdAndCallStatusIn(Long incidentId, List<CallStatus> statuses);
    long countByIncidentId(Long incidentId);
}
