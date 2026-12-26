package com.drishtisuraksha.backend.service;

import com.drishtisuraksha.backend.dto.request.VerificationRequest;
import com.drishtisuraksha.backend.dto.response.VerificationResponse;
import com.drishtisuraksha.backend.entity.Incident;
import com.drishtisuraksha.backend.entity.IncidentVerification;
import com.drishtisuraksha.backend.entity.ResponseHistory;
import com.drishtisuraksha.backend.entity.SystemLog;
import com.drishtisuraksha.backend.entity.User;
import com.drishtisuraksha.backend.enums.IncidentStatus;
import com.drishtisuraksha.backend.enums.VerificationStatus;
import com.drishtisuraksha.backend.exception.BadRequestException;
import com.drishtisuraksha.backend.repository.IncidentRepository;
import com.drishtisuraksha.backend.repository.IncidentVerificationRepository;
import com.drishtisuraksha.backend.repository.ResponseHistoryRepository;
import com.drishtisuraksha.backend.repository.SystemLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class VerificationService {

    private final IncidentService incidentService;
    private final UserService userService;
    private final IncidentRepository incidentRepository;
    private final IncidentVerificationRepository verificationRepository;
    private final ResponseHistoryRepository responseHistoryRepository;
    private final SystemLogRepository systemLogRepository;
    private final AlertService alertService;

    public VerificationService(
            IncidentService incidentService,
            UserService userService,
            IncidentRepository incidentRepository,
            IncidentVerificationRepository verificationRepository,
            ResponseHistoryRepository responseHistoryRepository,
            SystemLogRepository systemLogRepository,
            AlertService alertService
    ) {
        this.incidentService = incidentService;
        this.userService = userService;
        this.incidentRepository = incidentRepository;
        this.verificationRepository = verificationRepository;
        this.responseHistoryRepository = responseHistoryRepository;
        this.systemLogRepository = systemLogRepository;
        this.alertService = alertService;
    }

    @Transactional
    public VerificationResponse verifyIncident(Long incidentId, VerificationRequest request) {
        return recordDecision(incidentId, request, VerificationStatus.VERIFIED, IncidentStatus.VERIFIED);
    }

    @Transactional
    public VerificationResponse markFalseAlarm(Long incidentId, VerificationRequest request) {
        return recordDecision(incidentId, request, VerificationStatus.FALSE_ALARM, IncidentStatus.FALSE_ALARM);
    }

    @Transactional
    public VerificationResponse requestReview(Long incidentId, VerificationRequest request) {
        return recordDecision(incidentId, request, VerificationStatus.NEEDS_REVIEW, IncidentStatus.PENDING_VERIFICATION);
    }

    private VerificationResponse recordDecision(
            Long incidentId,
            VerificationRequest request,
            VerificationStatus decision,
            IncidentStatus nextIncidentStatus
    ) {
        Incident incident = incidentService.findEntityById(incidentId);
        if (incident.getIncidentStatus() == IncidentStatus.RESOLVED) {
            throw new BadRequestException("Cannot change verification for an already RESOLVED incident.");
        }

        User verifier = userService.findEntityById(request.getVerifiedByUserId());
        String previousStatus = incident.getIncidentStatus().name();

        IncidentVerification verification = new IncidentVerification();
        verification.setIncident(incident);
        verification.setVerifiedBy(verifier);
        verification.setVerificationStatus(decision);
        verification.setRemarks(request.getRemarks());
        IncidentVerification savedVerification = verificationRepository.save(verification);

        incident.setIncidentStatus(nextIncidentStatus);
        if (request.getConfirmedIncidentType() != null) {
            incident.setIncidentType(request.getConfirmedIncidentType());
        }
        if (request.getFinalSeverity() != null) {
            incident.setSeverity(request.getFinalSeverity());
        }
        if (decision == VerificationStatus.VERIFIED || decision == VerificationStatus.FALSE_ALARM) {
            incident.setVerifiedAt(Instant.now());
        }
        if (decision == VerificationStatus.FALSE_ALARM) {
            incident.setResolvedAt(Instant.now());
        }
        incidentRepository.save(incident);

        SystemLog log = new SystemLog();
        log.setUser(verifier);
        log.setActionType("INCIDENT_" + decision.name());
        log.setModuleName("INCIDENT_VERIFICATION");
        log.setDescription("Operator decision " + decision.name() + " for " + incident.getIncidentCode());
        systemLogRepository.save(log);

        ResponseHistory history = new ResponseHistory();
        history.setIncident(incident);
        history.setUpdatedBy(verifier);
        history.setPreviousStatus(previousStatus);
        history.setNewStatus(nextIncidentStatus.name());
        history.setRemarks(request.getRemarks() != null ? request.getRemarks() : "Verification decision: " + decision);
        responseHistoryRepository.save(history);

        if (decision == VerificationStatus.VERIFIED) {
            alertService.createAlertForIncident(
                    incident,
                    "INCIDENT_VERIFIED",
                    "Incident " + incident.getIncidentCode() + " verified by operator. Ready for simulated dispatch."
            );
        }

        return VerificationResponse.from(savedVerification);
    }
}
