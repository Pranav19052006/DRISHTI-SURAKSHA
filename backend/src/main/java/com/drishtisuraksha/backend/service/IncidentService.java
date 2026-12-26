package com.drishtisuraksha.backend.service;

import com.drishtisuraksha.backend.dto.request.IncidentCreateRequest;
import com.drishtisuraksha.backend.dto.request.IncidentSeverityUpdateRequest;
import com.drishtisuraksha.backend.dto.request.IncidentStatusUpdateRequest;
import com.drishtisuraksha.backend.dto.request.IncidentUpdateRequest;
import com.drishtisuraksha.backend.dto.response.IncidentResponse;
import com.drishtisuraksha.backend.dto.response.ResponseHistoryResponse;
import com.drishtisuraksha.backend.entity.Camera;
import com.drishtisuraksha.backend.entity.Incident;
import com.drishtisuraksha.backend.entity.ResponseHistory;
import com.drishtisuraksha.backend.entity.SystemLog;
import com.drishtisuraksha.backend.entity.User;
import com.drishtisuraksha.backend.repository.SystemLogRepository;
import com.drishtisuraksha.backend.enums.CameraStatus;
import com.drishtisuraksha.backend.enums.IncidentSeverity;
import com.drishtisuraksha.backend.enums.IncidentStatus;
import com.drishtisuraksha.backend.enums.IncidentType;
import com.drishtisuraksha.backend.exception.BadRequestException;
import com.drishtisuraksha.backend.exception.ResourceNotFoundException;
import com.drishtisuraksha.backend.repository.IncidentRepository;
import com.drishtisuraksha.backend.repository.ResponseHistoryRepository;
import com.drishtisuraksha.backend.util.IncidentCodeGenerator;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Set;

@Service
public class IncidentService {

    private static final Set<IncidentStatus> PRE_VERIFICATION_STATUSES = Set.of(
            IncidentStatus.DETECTED,
            IncidentStatus.PENDING_VERIFICATION
    );

    private static final Set<IncidentStatus> POST_VERIFICATION_STATUSES = Set.of(
            IncidentStatus.DISPATCH_REQUESTED,
            IncidentStatus.TEAM_ASSIGNED,
            IncidentStatus.RESPONSE_IN_PROGRESS,
            IncidentStatus.RESOLVED
    );

    private final IncidentRepository incidentRepository;
    private final ResponseHistoryRepository responseHistoryRepository;
    private final SystemLogRepository systemLogRepository;
    private final CameraService cameraService;
    private final UserService userService;
    private final AlertService alertService;
    private final IncidentCodeGenerator codeGenerator;

    public IncidentService(
            IncidentRepository incidentRepository,
            ResponseHistoryRepository responseHistoryRepository,
            SystemLogRepository systemLogRepository,
            CameraService cameraService,
            UserService userService,
            AlertService alertService,
            IncidentCodeGenerator codeGenerator
    ) {
        this.incidentRepository = incidentRepository;
        this.responseHistoryRepository = responseHistoryRepository;
        this.systemLogRepository = systemLogRepository;
        this.cameraService = cameraService;
        this.userService = userService;
        this.alertService = alertService;
        this.codeGenerator = codeGenerator;
    }

    @Transactional
    public IncidentResponse createIncident(IncidentCreateRequest request) {
        Camera camera = cameraService.findEntityById(request.getCameraId());
        if (camera.getCameraStatus() != CameraStatus.ONLINE) {
            throw new BadRequestException("Cannot create monitoring incident for non-ONLINE camera: " + camera.getCameraCode());
        }

        String code = generateUniqueIncidentCode();

        Incident incident = new Incident();
        incident.setIncidentCode(code);
        incident.setCamera(camera);
        incident.setIncidentType(request.getIncidentType());
        incident.setDescription(request.getDescription());
        incident.setSeverity(request.getSeverity());
        incident.setLatitude(request.getLatitude());
        incident.setLongitude(request.getLongitude());
        // Business rule: new incidents start as PENDING_VERIFICATION, never auto-verified.
        incident.setIncidentStatus(IncidentStatus.PENDING_VERIFICATION);
        incident.setDetectedAt(request.getDetectedAt() != null ? request.getDetectedAt() : Instant.now());

        Incident saved = incidentRepository.save(incident);

        ResponseHistory history = new ResponseHistory();
        history.setIncident(saved);
        history.setPreviousStatus(null);
        history.setNewStatus(saved.getIncidentStatus().name());
        history.setRemarks("Suspected incident created and queued for operator verification.");
        responseHistoryRepository.save(history);

        alertService.createAlertForIncident(
                saved,
                "VERIFICATION_REQUIRED",
                "Suspected " + saved.getIncidentType() + " (" + saved.getIncidentCode() + ") requires operator verification."
        );

        return IncidentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public IncidentResponse getIncidentById(Long id) {
        return IncidentResponse.from(findEntityById(id));
    }

    @Transactional(readOnly = true)
    public IncidentResponse getIncidentByCode(String incidentCode) {
        Incident incident = incidentRepository.findByIncidentCode(incidentCode)
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found with code: " + incidentCode));
        return IncidentResponse.from(incident);
    }

    @Transactional(readOnly = true)
    public Page<IncidentResponse> getAllIncidents(Pageable pageable) {
        return incidentRepository.findAll(pageable).map(IncidentResponse::from);
    }

    @Transactional(readOnly = true)
    public Page<IncidentResponse> getIncidentsByStatus(IncidentStatus status, Pageable pageable) {
        return incidentRepository.findByIncidentStatus(status, pageable).map(IncidentResponse::from);
    }

    @Transactional(readOnly = true)
    public Page<IncidentResponse> getIncidentsBySeverity(IncidentSeverity severity, Pageable pageable) {
        return incidentRepository.findBySeverity(severity, pageable).map(IncidentResponse::from);
    }

    @Transactional(readOnly = true)
    public Page<IncidentResponse> getIncidentsByType(IncidentType type, Pageable pageable) {
        return incidentRepository.findByIncidentType(type, pageable).map(IncidentResponse::from);
    }

    @Transactional(readOnly = true)
    public List<IncidentResponse> getRecentIncidents() {
        return incidentRepository.findTop10ByOrderByDetectedAtDesc().stream()
                .map(IncidentResponse::from)
                .toList();
    }

    @Transactional
    public IncidentResponse updateIncidentStatus(Long id, IncidentStatusUpdateRequest request) {
        Incident incident = findEntityById(id);
        IncidentStatus current = incident.getIncidentStatus();
        IncidentStatus target = request.getIncidentStatus();

        if (current == IncidentStatus.FALSE_ALARM && target != IncidentStatus.FALSE_ALARM) {
            throw new BadRequestException("Cannot transition a FALSE_ALARM incident to " + target);
        }
        if (PRE_VERIFICATION_STATUSES.contains(current) && POST_VERIFICATION_STATUSES.contains(target)) {
            throw new BadRequestException("Incident must be verified by an operator before transitioning to " + target);
        }

        User updatedBy = request.getUpdatedByUserId() != null
                ? userService.findEntityById(request.getUpdatedByUserId())
                : null;

        incident.setIncidentStatus(target);
        if (target == IncidentStatus.RESOLVED && incident.getResolvedAt() == null) {
            incident.setResolvedAt(Instant.now());
        }

        Incident saved = incidentRepository.save(incident);

        ResponseHistory history = new ResponseHistory();
        history.setIncident(saved);
        history.setUpdatedBy(updatedBy);
        history.setPreviousStatus(current.name());
        history.setNewStatus(target.name());
        history.setRemarks(request.getRemarks() != null ? request.getRemarks() : "Incident status updated.");
        responseHistoryRepository.save(history);

        return IncidentResponse.from(saved);
    }

    @Transactional
    public IncidentResponse updateIncidentDetails(Long id, IncidentUpdateRequest request) {
        Incident incident = findEntityById(id);
        incident.setIncidentType(request.getIncidentType());
        if (request.getDescription() != null) {
            incident.setDescription(request.getDescription());
        }
        if (request.getLatitude() != null) {
            incident.setLatitude(request.getLatitude());
        }
        if (request.getLongitude() != null) {
            incident.setLongitude(request.getLongitude());
        }
        return IncidentResponse.from(incidentRepository.save(incident));
    }

    @Transactional
    public IncidentResponse updateSeverity(Long id, IncidentSeverityUpdateRequest request) {
        Incident incident = findEntityById(id);
        IncidentSeverity previous = incident.getSeverity();
        User actor = request.getUpdatedByUserId() != null
                ? userService.findEntityById(request.getUpdatedByUserId())
                : null;

        incident.setSeverity(request.getSeverity());
        Incident saved = incidentRepository.save(incident);

        ResponseHistory history = new ResponseHistory();
        history.setIncident(saved);
        history.setUpdatedBy(actor);
        history.setPreviousStatus("SEVERITY:" + previous.name());
        history.setNewStatus("SEVERITY:" + request.getSeverity().name());
        history.setRemarks("Severity changed: " + request.getReason());
        responseHistoryRepository.save(history);

        SystemLog log = new SystemLog();
        log.setUser(actor);
        log.setActionType("INCIDENT_SEVERITY_CHANGED");
        log.setModuleName("INCIDENT_MANAGEMENT");
        log.setDescription("Changed severity of " + saved.getIncidentCode() + " from " + previous + " to " + request.getSeverity());
        systemLogRepository.save(log);

        return IncidentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<ResponseHistoryResponse> getIncidentHistory(Long id) {
        findEntityById(id);
        return responseHistoryRepository.findByIncidentIdOrderByUpdatedAtAsc(id).stream()
                .map(ResponseHistoryResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public Incident findEntityById(Long id) {
        return incidentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found with id: " + id));
    }

    private String generateUniqueIncidentCode() {
        long count = incidentRepository.count();
        String candidate = codeGenerator.generate(count);
        while (incidentRepository.existsByIncidentCode(candidate)) {
            count++;
            candidate = codeGenerator.generate(count);
        }
        return candidate;
    }
}
