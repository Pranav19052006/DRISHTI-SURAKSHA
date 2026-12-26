package com.drishtisuraksha.backend.service;

import com.drishtisuraksha.backend.dto.request.DispatchCreateRequest;
import com.drishtisuraksha.backend.dto.request.DispatchStatusUpdateRequest;
import com.drishtisuraksha.backend.dto.response.DispatchResponse;
import com.drishtisuraksha.backend.entity.*;
import com.drishtisuraksha.backend.enums.DispatchStatus;
import com.drishtisuraksha.backend.enums.IncidentStatus;
import com.drishtisuraksha.backend.enums.TeamAvailability;
import com.drishtisuraksha.backend.enums.UserRole;
import com.drishtisuraksha.backend.exception.BadRequestException;
import com.drishtisuraksha.backend.exception.DuplicateResourceException;
import com.drishtisuraksha.backend.exception.ResourceNotFoundException;
import com.drishtisuraksha.backend.repository.DispatchRequestRepository;
import com.drishtisuraksha.backend.repository.IncidentRepository;
import com.drishtisuraksha.backend.repository.ResponseHistoryRepository;
import com.drishtisuraksha.backend.repository.ResponseTeamRepository;
import com.drishtisuraksha.backend.security.CustomUserDetails;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * Manages simulated emergency dispatch workflows.
 * All dispatches are academic simulations and never contact real emergency services.
 */
@Service
public class DispatchService {

    private static final List<DispatchStatus> ACTIVE_DISPATCH_STATUSES = List.of(
            DispatchStatus.REQUESTED,
            DispatchStatus.APPROVED,
            DispatchStatus.TEAM_ASSIGNED,
            DispatchStatus.EN_ROUTE,
            DispatchStatus.ARRIVED
    );

    private final DispatchRequestRepository dispatchRepository;
    private final IncidentRepository incidentRepository;
    private final ResponseTeamRepository teamRepository;
    private final ResponseHistoryRepository historyRepository;
    private final IncidentService incidentService;
    private final ResponseTeamService teamService;
    private final UserService userService;

    public DispatchService(
            DispatchRequestRepository dispatchRepository,
            IncidentRepository incidentRepository,
            ResponseTeamRepository teamRepository,
            ResponseHistoryRepository historyRepository,
            IncidentService incidentService,
            ResponseTeamService teamService,
            UserService userService
    ) {
        this.dispatchRepository = dispatchRepository;
        this.incidentRepository = incidentRepository;
        this.teamRepository = teamRepository;
        this.historyRepository = historyRepository;
        this.incidentService = incidentService;
        this.teamService = teamService;
        this.userService = userService;
    }

    @Transactional
    public DispatchResponse createDispatchRequest(DispatchCreateRequest request) {
        Incident incident = incidentService.findEntityById(request.getIncidentId());
        if (incident.getIncidentStatus() != IncidentStatus.VERIFIED
                && incident.getIncidentStatus() != IncidentStatus.DISPATCH_REQUESTED
                && incident.getIncidentStatus() != IncidentStatus.TEAM_ASSIGNED) {
            throw new BadRequestException(
                    "Only VERIFIED incidents can be dispatched. Current status: " + incident.getIncidentStatus());
        }

        ResponseTeam team = teamService.findEntityById(request.getTeamId());
        if (dispatchRepository.existsByIncidentIdAndTeamIdAndDispatchStatusIn(
                incident.getId(), team.getId(), ACTIVE_DISPATCH_STATUSES)) {
            throw new DuplicateResourceException(
                    "An active simulated dispatch for this team already exists on incident: " + incident.getIncidentCode());
        }
        if (team.getAvailabilityStatus() != TeamAvailability.AVAILABLE) {
            throw new BadRequestException(
                    "Response team is not AVAILABLE (current status: " + team.getAvailabilityStatus() + ")");
        }

        User requestedBy = userService.findEntityById(request.getRequestedByUserId());

        DispatchRequest dispatch = new DispatchRequest();
        dispatch.setIncident(incident);
        dispatch.setTeam(team);
        dispatch.setRequestedBy(requestedBy);
        dispatch.setDispatchStatus(DispatchStatus.REQUESTED);
        dispatch.setDispatchNotes(request.getDispatchNotes());
        DispatchRequest saved = dispatchRepository.save(dispatch);

        String previousStatus = incident.getIncidentStatus().name();
        incident.setIncidentStatus(IncidentStatus.DISPATCH_REQUESTED);
        incidentRepository.save(incident);

        recordHistory(incident, team, requestedBy, previousStatus, IncidentStatus.DISPATCH_REQUESTED.name(),
                "Simulated dispatch requested for team " + team.getTeamName());

        return DispatchResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public Page<DispatchResponse> getAllDispatches(Pageable pageable) {
        return dispatchRepository.findAll(pageable).map(DispatchResponse::from);
    }

    @Transactional(readOnly = true)
    public DispatchResponse getDispatchById(Long id) {
        return DispatchResponse.from(findEntityById(id));
    }

    @Transactional(readOnly = true)
    public Page<DispatchResponse> getMyDispatches(CustomUserDetails user, Pageable pageable) {
        if (user.getPhoneNumber() == null || user.getPhoneNumber().isBlank()) {
            return Page.empty(pageable);
        }
        return dispatchRepository.findByTeamContactNumber(user.getPhoneNumber(), pageable)
                .map(DispatchResponse::from);
    }

    @Transactional(readOnly = true)
    public DispatchResponse getDispatchByIdForUser(Long id, CustomUserDetails user) {
        DispatchRequest dispatch = findEntityById(id);
        enforceResponderOwnership(dispatch, user);
        return DispatchResponse.from(dispatch);
    }

    @Transactional
    public DispatchResponse updateDispatchStatusForUser(
            Long id,
            DispatchStatusUpdateRequest request,
            CustomUserDetails user
    ) {
        DispatchRequest dispatch = findEntityById(id);
        enforceResponderOwnership(dispatch, user);

        if (user != null && user.getRole() == UserRole.RESPONDER) {
            DispatchStatus target = request.getDispatchStatus();
            if (target != DispatchStatus.EN_ROUTE
                    && target != DispatchStatus.ARRIVED
                    && target != DispatchStatus.COMPLETED) {
                throw new AccessDeniedException("Responders may only update status to EN_ROUTE, ARRIVED, or COMPLETED.");
            }
        }
        return updateDispatchStatus(id, request);
    }

    private void enforceResponderOwnership(DispatchRequest dispatch, CustomUserDetails user) {
        if (user != null && user.getRole() == UserRole.RESPONDER) {
            String teamContact = dispatch.getTeam().getContactNumber();
            if (user.getPhoneNumber() == null || !user.getPhoneNumber().equals(teamContact)) {
                throw new AccessDeniedException("You do not have permission to access another team's dispatch.");
            }
        }
    }

    @Transactional
    public DispatchResponse approveDispatch(Long id) {
        DispatchRequest dispatch = findEntityById(id);
        if (dispatch.getDispatchStatus() != DispatchStatus.REQUESTED) {
            throw new BadRequestException("Only REQUESTED dispatches can be approved.");
        }
        if (dispatch.getIncident().getIncidentStatus() == IncidentStatus.FALSE_ALARM) {
            throw new BadRequestException("False alarms cannot be dispatched.");
        }

        dispatch.setDispatchStatus(DispatchStatus.APPROVED);
        return DispatchResponse.from(dispatchRepository.save(dispatch));
    }

    @Transactional
    public DispatchResponse assignTeam(Long dispatchId, Long teamId) {
        DispatchRequest dispatch = findEntityById(dispatchId);
        if (dispatch.getDispatchStatus() != DispatchStatus.APPROVED
                && dispatch.getDispatchStatus() != DispatchStatus.REQUESTED) {
            throw new BadRequestException("Dispatch cannot be assigned in status: " + dispatch.getDispatchStatus());
        }

        ResponseTeam team = teamService.findEntityById(teamId);
        if (team.getAvailabilityStatus() != TeamAvailability.AVAILABLE) {
            throw new BadRequestException("Cannot assign busy or offline team: " + team.getTeamName());
        }

        team.setAvailabilityStatus(TeamAvailability.BUSY);
        teamRepository.save(team);

        dispatch.setTeam(team);
        dispatch.setDispatchStatus(DispatchStatus.TEAM_ASSIGNED);
        dispatch.setAssignedAt(Instant.now());
        DispatchRequest saved = dispatchRepository.save(dispatch);

        Incident incident = dispatch.getIncident();
        String prev = incident.getIncidentStatus().name();
        incident.setIncidentStatus(IncidentStatus.TEAM_ASSIGNED);
        incidentRepository.save(incident);

        recordHistory(incident, team, dispatch.getRequestedBy(), prev, IncidentStatus.TEAM_ASSIGNED.name(),
                "Simulated team assigned: " + team.getTeamName());

        return DispatchResponse.from(saved);
    }

    @Transactional
    public DispatchResponse updateDispatchStatus(Long id, DispatchStatusUpdateRequest request) {
        DispatchRequest dispatch = findEntityById(id);
        DispatchStatus target = request.getDispatchStatus();

        if (dispatch.getDispatchStatus() == DispatchStatus.CANCELLED
                || dispatch.getDispatchStatus() == DispatchStatus.COMPLETED) {
            throw new BadRequestException("Cannot update a " + dispatch.getDispatchStatus() + " dispatch.");
        }

        dispatch.setDispatchStatus(target);
        Incident incident = dispatch.getIncident();
        String prevIncidentStatus = incident.getIncidentStatus().name();
        User actor = request.getUpdatedByUserId() != null ? userService.findEntityById(request.getUpdatedByUserId()) : null;

        if (target == DispatchStatus.EN_ROUTE || target == DispatchStatus.ARRIVED) {
            incident.setIncidentStatus(IncidentStatus.RESPONSE_IN_PROGRESS);
            incidentRepository.save(incident);
            recordHistory(incident, dispatch.getTeam(), actor, prevIncidentStatus,
                    IncidentStatus.RESPONSE_IN_PROGRESS.name(), request.getRemarks());
        } else if (target == DispatchStatus.COMPLETED) {
            completeInternal(dispatch, actor, request.getRemarks());
        } else if (target == DispatchStatus.CANCELLED) {
            cancelInternal(dispatch, actor, request.getRemarks());
        }

        return DispatchResponse.from(dispatchRepository.save(dispatch));
    }

    @Transactional
    public DispatchResponse cancelDispatch(Long id) {
        DispatchRequest dispatch = findEntityById(id);
        if (dispatch.getDispatchStatus() == DispatchStatus.COMPLETED
                || dispatch.getDispatchStatus() == DispatchStatus.CANCELLED) {
            throw new BadRequestException("Dispatch is already " + dispatch.getDispatchStatus());
        }
        cancelInternal(dispatch, dispatch.getRequestedBy(), "Simulated dispatch cancelled.");
        return DispatchResponse.from(dispatchRepository.save(dispatch));
    }

    private void completeInternal(DispatchRequest dispatch, User actor, String remarks) {
        dispatch.setDispatchStatus(DispatchStatus.COMPLETED);
        dispatch.setCompletedAt(Instant.now());

        ResponseTeam team = dispatch.getTeam();
        team.setAvailabilityStatus(TeamAvailability.AVAILABLE);
        teamRepository.save(team);

        Incident incident = dispatch.getIncident();
        String prev = incident.getIncidentStatus().name();
        incident.setIncidentStatus(IncidentStatus.RESOLVED);
        incident.setResolvedAt(Instant.now());
        incidentRepository.save(incident);

        recordHistory(incident, team, actor, prev, IncidentStatus.RESOLVED.name(),
                remarks != null ? remarks : "Simulated dispatch completed and incident resolved.");
    }

    private void cancelInternal(DispatchRequest dispatch, User actor, String remarks) {
        dispatch.setDispatchStatus(DispatchStatus.CANCELLED);

        ResponseTeam team = dispatch.getTeam();
        if (team.getAvailabilityStatus() == TeamAvailability.BUSY) {
            team.setAvailabilityStatus(TeamAvailability.AVAILABLE);
            teamRepository.save(team);
        }

        Incident incident = dispatch.getIncident();
        String prev = incident.getIncidentStatus().name();
        incident.setIncidentStatus(IncidentStatus.VERIFIED);
        incidentRepository.save(incident);

        recordHistory(incident, team, actor, prev, IncidentStatus.VERIFIED.name(), remarks);
    }

    private void recordHistory(
            Incident incident,
            ResponseTeam team,
            User updatedBy,
            String previousStatus,
            String newStatus,
            String remarks
    ) {
        ResponseHistory history = new ResponseHistory();
        history.setIncident(incident);
        history.setTeam(team);
        history.setUpdatedBy(updatedBy);
        history.setPreviousStatus(previousStatus);
        history.setNewStatus(newStatus);
        history.setRemarks(remarks);
        historyRepository.save(history);
    }

    private DispatchRequest findEntityById(Long id) {
        return dispatchRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Dispatch request not found with id: " + id));
    }
}
