package com.drishtisuraksha.backend.repository;

import com.drishtisuraksha.backend.entity.DispatchRequest;
import com.drishtisuraksha.backend.enums.DispatchStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DispatchRequestRepository extends JpaRepository<DispatchRequest, Long> {
    Page<DispatchRequest> findByIncidentId(Long incidentId, Pageable pageable);
    Page<DispatchRequest> findByDispatchStatus(DispatchStatus dispatchStatus, Pageable pageable);
    Page<DispatchRequest> findByTeamId(Long teamId, Pageable pageable);
    Page<DispatchRequest> findByTeamContactNumber(String contactNumber, Pageable pageable);
    boolean existsByIncidentIdAndDispatchStatusIn(Long incidentId, List<DispatchStatus> statuses);
    boolean existsByIncidentIdAndTeamIdAndDispatchStatusIn(Long incidentId, Long teamId, List<DispatchStatus> statuses);
}
