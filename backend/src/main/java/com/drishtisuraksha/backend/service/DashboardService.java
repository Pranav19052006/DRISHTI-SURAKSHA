package com.drishtisuraksha.backend.service;

import com.drishtisuraksha.backend.dto.response.DashboardSummaryResponse;
import com.drishtisuraksha.backend.dto.response.IncidentResponse;
import com.drishtisuraksha.backend.enums.CameraStatus;
import com.drishtisuraksha.backend.enums.IncidentStatus;
import com.drishtisuraksha.backend.enums.TeamAvailability;
import com.drishtisuraksha.backend.repository.CameraRepository;
import com.drishtisuraksha.backend.repository.IncidentRepository;
import com.drishtisuraksha.backend.repository.ResponseTeamRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DashboardService {

    private static final List<IncidentStatus> ACTIVE_STATUSES = List.of(
            IncidentStatus.VERIFIED,
            IncidentStatus.DISPATCH_REQUESTED,
            IncidentStatus.TEAM_ASSIGNED,
            IncidentStatus.RESPONSE_IN_PROGRESS
    );

    private final IncidentRepository incidentRepository;
    private final CameraRepository cameraRepository;
    private final ResponseTeamRepository responseTeamRepository;

    public DashboardService(
            IncidentRepository incidentRepository,
            CameraRepository cameraRepository,
            ResponseTeamRepository responseTeamRepository
    ) {
        this.incidentRepository = incidentRepository;
        this.cameraRepository = cameraRepository;
        this.responseTeamRepository = responseTeamRepository;
    }

    @Transactional(readOnly = true)
    public DashboardSummaryResponse getSummary() {
        DashboardSummaryResponse summary = new DashboardSummaryResponse();
        summary.setTotalIncidents(incidentRepository.count());
        summary.setPendingVerification(incidentRepository.countByIncidentStatus(IncidentStatus.PENDING_VERIFICATION));
        summary.setVerifiedIncidents(incidentRepository.countByIncidentStatus(IncidentStatus.VERIFIED));
        summary.setActiveIncidents(incidentRepository.countByIncidentStatusIn(ACTIVE_STATUSES));
        summary.setResolvedIncidents(incidentRepository.countByIncidentStatus(IncidentStatus.RESOLVED));
        summary.setFalseAlarms(incidentRepository.countByIncidentStatus(IncidentStatus.FALSE_ALARM));
        summary.setOnlineCameras(cameraRepository.countByCameraStatus(CameraStatus.ONLINE));
        summary.setOfflineCameras(cameraRepository.countByCameraStatus(CameraStatus.OFFLINE));
        summary.setAvailableResponseTeams(responseTeamRepository.countByAvailabilityStatus(TeamAvailability.AVAILABLE));
        return summary;
    }

    @Transactional(readOnly = true)
    public Map<String, Long> getIncidentsBySeverity() {
        Map<String, Long> result = new LinkedHashMap<>();
        for (Object[] row : incidentRepository.countGroupedBySeverity()) {
            result.put(row[0].toString(), (Long) row[1]);
        }
        return result;
    }

    @Transactional(readOnly = true)
    public Map<String, Long> getIncidentsByType() {
        Map<String, Long> result = new LinkedHashMap<>();
        for (Object[] row : incidentRepository.countGroupedByType()) {
            result.put(row[0].toString(), (Long) row[1]);
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<IncidentResponse> getRecentIncidents() {
        return incidentRepository.findTop10ByOrderByDetectedAtDesc().stream()
                .map(IncidentResponse::from)
                .toList();
    }
}
