package com.drishtisuraksha.backend.repository;

import com.drishtisuraksha.backend.entity.AiDetection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;

public interface AiDetectionRepository extends JpaRepository<AiDetection, Long> {
    Page<AiDetection> findByCameraId(Long cameraId, Pageable pageable);
    Page<AiDetection> findByIncidentId(Long incidentId, Pageable pageable);
    Page<AiDetection> findByDetectedAtBetween(Instant start, Instant end, Pageable pageable);
}
