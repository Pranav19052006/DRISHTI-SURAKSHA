package com.drishtisuraksha.backend.repository;

import com.drishtisuraksha.backend.entity.Incident;
import com.drishtisuraksha.backend.enums.IncidentSeverity;
import com.drishtisuraksha.backend.enums.IncidentStatus;
import com.drishtisuraksha.backend.enums.IncidentType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface IncidentRepository extends JpaRepository<Incident, Long> {
    Optional<Incident> findByIncidentCode(String incidentCode);
    boolean existsByIncidentCode(String incidentCode);
    Page<Incident> findByIncidentStatus(IncidentStatus status, Pageable pageable);
    Page<Incident> findBySeverity(IncidentSeverity severity, Pageable pageable);
    Page<Incident> findByIncidentType(IncidentType type, Pageable pageable);
    Page<Incident> findByDetectedAtBetween(Instant start, Instant end, Pageable pageable);
    Optional<Incident> findFirstByCameraIdAndIncidentTypeAndIncidentStatusInAndDetectedAtAfterOrderByDetectedAtDesc(
            Long cameraId,
            IncidentType incidentType,
            List<IncidentStatus> statuses,
            Instant detectedAfter
    );
    List<Incident> findTop10ByOrderByDetectedAtDesc();
    long countByIncidentStatus(IncidentStatus status);
    long countByIncidentStatusIn(List<IncidentStatus> statuses);
    long countBySeverity(IncidentSeverity severity);

    @Query("SELECT i.severity, COUNT(i) FROM Incident i GROUP BY i.severity")
    List<Object[]> countGroupedBySeverity();

    @Query("SELECT i.incidentType, COUNT(i) FROM Incident i GROUP BY i.incidentType")
    List<Object[]> countGroupedByType();
}
