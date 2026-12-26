package com.drishtisuraksha.backend.incident;

import com.drishtisuraksha.backend.dto.request.*;
import com.drishtisuraksha.backend.dto.response.DispatchResponse;
import com.drishtisuraksha.backend.dto.response.IncidentResponse;
import com.drishtisuraksha.backend.entity.*;
import com.drishtisuraksha.backend.enums.*;
import com.drishtisuraksha.backend.exception.BadRequestException;
import com.drishtisuraksha.backend.exception.DuplicateResourceException;
import com.drishtisuraksha.backend.repository.*;
import com.drishtisuraksha.backend.security.CustomUserDetails;
import com.drishtisuraksha.backend.service.*;
import com.drishtisuraksha.backend.util.IncidentCodeGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for Part 8 Incident Lifecycle, Verification, Team Matching,
 * Simulated Dispatch, and Responder Access Restrictions.
 */
class IncidentWorkflowUnitTest {

    private Incident incident;
    private ResponseTeam availableTeam;
    private ResponseTeam offlineTeam;
    private User operatorUser;
    private User responderUser;
    private DispatchRequest storedDispatch;
    private boolean duplicateActiveDispatch = false;
    private final List<ResponseHistory> histories = new ArrayList<>();

    private IncidentService incidentService;
    private VerificationService verificationService;
    private TeamMatchingService teamMatchingService;
    private DispatchService dispatchService;

    @BeforeEach
    void setUp() {
        histories.clear();
        duplicateActiveDispatch = false;

        Camera cam = new Camera();
        cam.setId(1L);
        cam.setCameraCode("CAM-DEMO-001");
        cam.setCameraStatus(CameraStatus.ONLINE);

        operatorUser = new User();
        operatorUser.setId(2L);
        operatorUser.setFullName("Demo Operator");
        operatorUser.setEmail("operator@demo.local");
        operatorUser.setPasswordHash("hash");
        operatorUser.setRole(UserRole.OPERATOR);
        operatorUser.setAccountStatus(AccountStatus.ACTIVE);

        responderUser = new User();
        responderUser.setId(3L);
        responderUser.setFullName("Demo Responder");
        responderUser.setEmail("responder@demo.local");
        responderUser.setPhoneNumber("+91-90000-10001");
        responderUser.setPasswordHash("hash");
        responderUser.setRole(UserRole.RESPONDER);
        responderUser.setAccountStatus(AccountStatus.ACTIVE);

        incident = new Incident();
        incident.setId(10L);
        incident.setIncidentCode("DS-2026-0010");
        incident.setCamera(cam);
        incident.setIncidentType(IncidentType.FIRE);
        incident.setSeverity(IncidentSeverity.HIGH);
        incident.setLatitude(new BigDecimal("28.6139000"));
        incident.setLongitude(new BigDecimal("77.2090000"));
        incident.setIncidentStatus(IncidentStatus.PENDING_VERIFICATION);

        availableTeam = new ResponseTeam();
        availableTeam.setId(1L);
        availableTeam.setTeamName("Demo Fire Unit (Simulated)");
        availableTeam.setTeamType(TeamType.FIRE_BRIGADE);
        availableTeam.setContactNumber("+91-90000-10001");
        availableTeam.setAvailabilityStatus(TeamAvailability.AVAILABLE);

        offlineTeam = new ResponseTeam();
        offlineTeam.setId(2L);
        offlineTeam.setTeamName("Offline Unit");
        offlineTeam.setTeamType(TeamType.AMBULANCE);
        offlineTeam.setContactNumber("+91-90000-99999");
        offlineTeam.setAvailabilityStatus(TeamAvailability.OFFLINE);

        storedDispatch = new DispatchRequest();
        storedDispatch.setId(100L);
        storedDispatch.setIncident(incident);
        storedDispatch.setTeam(availableTeam);
        storedDispatch.setRequestedBy(operatorUser);
        storedDispatch.setDispatchStatus(DispatchStatus.TEAM_ASSIGNED);

        IncidentRepository incRepo = (IncidentRepository) Proxy.newProxyInstance(
                IncidentRepository.class.getClassLoader(),
                new Class[]{IncidentRepository.class},
                (p, m, a) -> switch (m.getName()) {
                    case "findById" -> Optional.of(incident);
                    case "save" -> a[0];
                    case "count" -> 1L;
                    case "existsByIncidentCode" -> false;
                    default -> null;
                });

        ResponseHistoryRepository histRepo = (ResponseHistoryRepository) Proxy.newProxyInstance(
                ResponseHistoryRepository.class.getClassLoader(),
                new Class[]{ResponseHistoryRepository.class},
                (p, m, a) -> {
                    if ("save".equals(m.getName())) {
                        ResponseHistory h = (ResponseHistory) a[0];
                        histories.add(h);
                        return h;
                    }
                    if ("findByIncidentIdOrderByUpdatedAtAsc".equals(m.getName())) {
                        return histories;
                    }
                    return null;
                });

        SystemLogRepository logRepo = (SystemLogRepository) Proxy.newProxyInstance(
                SystemLogRepository.class.getClassLoader(),
                new Class[]{SystemLogRepository.class},
                (p, m, a) -> "save".equals(m.getName()) ? a[0] : null);

        IncidentVerificationRepository verRepo = (IncidentVerificationRepository) Proxy.newProxyInstance(
                IncidentVerificationRepository.class.getClassLoader(),
                new Class[]{IncidentVerificationRepository.class},
                (p, m, a) -> "save".equals(m.getName()) ? a[0] : null);

        ResponseTeamRepository teamRepo = (ResponseTeamRepository) Proxy.newProxyInstance(
                ResponseTeamRepository.class.getClassLoader(),
                new Class[]{ResponseTeamRepository.class},
                (p, m, a) -> switch (m.getName()) {
                    case "findByAvailabilityStatusAndTeamType" -> List.of(availableTeam);
                    case "save" -> a[0];
                    default -> null;
                });

        DispatchRequestRepository dispRepo = (DispatchRequestRepository) Proxy.newProxyInstance(
                DispatchRequestRepository.class.getClassLoader(),
                new Class[]{DispatchRequestRepository.class},
                (p, m, a) -> switch (m.getName()) {
                    case "existsByIncidentIdAndTeamIdAndDispatchStatusIn" -> duplicateActiveDispatch;
                    case "findById" -> Optional.of(storedDispatch);
                    case "save" -> a[0];
                    default -> null;
                });

        CameraService camSvc = new CameraService(null) {
            @Override public Camera findEntityById(Long id) { return cam; }
        };
        UserService userSvc = new UserService(null, null) {
            @Override public User findEntityById(Long id) { return id == 3L ? responderUser : operatorUser; }
        };
        AlertService alertSvc = new AlertService(null) {
            @Override public EmergencyAlert createAlertForIncident(Incident i, String t, String msg) { return new EmergencyAlert(); }
        };

        incidentService = new IncidentService(incRepo, histRepo, logRepo, camSvc, userSvc, alertSvc, new IncidentCodeGenerator());
        verificationService = new VerificationService(incidentService, userSvc, incRepo, verRepo, histRepo, logRepo, alertSvc);
        teamMatchingService = new TeamMatchingService(incidentService, teamRepo);

        ResponseTeamService teamSvc = new ResponseTeamService(teamRepo, dispRepo) {
            @Override public ResponseTeam findEntityById(Long id) { return id == 2L ? offlineTeam : availableTeam; }
        };
        dispatchService = new DispatchService(dispRepo, incRepo, teamRepo, histRepo, incidentService, teamSvc, userSvc);
    }

    @Test
    void invalidTransitionBeforeVerificationIsBlocked() {
        IncidentStatusUpdateRequest req = new IncidentStatusUpdateRequest();
        req.setIncidentStatus(IncidentStatus.TEAM_ASSIGNED);
        assertThrows(BadRequestException.class, () -> incidentService.updateIncidentStatus(10L, req));
    }

    @Test
    void verificationAndSeverityUpdateCreateAuditHistory() {
        VerificationRequest verReq = new VerificationRequest();
        verReq.setVerifiedByUserId(2L);
        verReq.setRemarks("Verified fire on camera");
        verificationService.verifyIncident(10L, verReq);
        assertEquals(IncidentStatus.VERIFIED, incident.getIncidentStatus());

        IncidentSeverityUpdateRequest sevReq = new IncidentSeverityUpdateRequest();
        sevReq.setSeverity(IncidentSeverity.CRITICAL);
        sevReq.setReason("Spreading smoke");
        sevReq.setUpdatedByUserId(2L);
        IncidentResponse updated = incidentService.updateSeverity(10L, sevReq);

        assertEquals(IncidentSeverity.CRITICAL, updated.getSeverity());
        assertEquals(2, histories.size());
    }

    @Test
    void teamRecommendationMatchesIncidentCategory() {
        incident.setIncidentStatus(IncidentStatus.VERIFIED);
        assertEquals(TeamType.FIRE_BRIGADE, teamMatchingService.recommendTeamType(IncidentType.FIRE));
        assertEquals(TeamType.AMBULANCE, teamMatchingService.recommendTeamType(IncidentType.ACCIDENT));
        assertEquals(TeamType.POLICE, teamMatchingService.recommendTeamType(IncidentType.CROWD_DISTURBANCE));

        Map<String, Object> rec = teamMatchingService.recommendTeamsForIncident(10L);
        assertEquals("FIRE_BRIGADE", rec.get("recommendedTeamType"));
    }

    @Test
    void dispatchRejectsUnverifiedIncidentOfflineTeamAndDuplicates() {
        DispatchCreateRequest req = new DispatchCreateRequest();
        req.setIncidentId(10L);
        req.setTeamId(1L);
        req.setRequestedByUserId(2L);

        // Unverified -> rejected
        assertThrows(BadRequestException.class, () -> dispatchService.createDispatchRequest(req));

        // Verified + Offline team -> rejected
        incident.setIncidentStatus(IncidentStatus.VERIFIED);
        req.setTeamId(2L);
        assertThrows(BadRequestException.class, () -> dispatchService.createDispatchRequest(req));

        // Duplicate active dispatch -> rejected
        req.setTeamId(1L);
        duplicateActiveDispatch = true;
        assertThrows(DuplicateResourceException.class, () -> dispatchService.createDispatchRequest(req));
    }

    @Test
    void responderOwnershipAndAllowedStatusEnforced() {
        User otherResponder = new User();
        otherResponder.setId(99L);
        otherResponder.setEmail("other@demo.local");
        otherResponder.setPhoneNumber("+91-00000-00000");
        otherResponder.setPasswordHash("hash");
        otherResponder.setRole(UserRole.RESPONDER);
        otherResponder.setAccountStatus(AccountStatus.ACTIVE);

        assertThrows(AccessDeniedException.class,
                () -> dispatchService.getDispatchByIdForUser(100L, new CustomUserDetails(otherResponder)));

        DispatchStatusUpdateRequest cancelReq = new DispatchStatusUpdateRequest();
        cancelReq.setDispatchStatus(DispatchStatus.CANCELLED);
        assertThrows(AccessDeniedException.class,
                () -> dispatchService.updateDispatchStatusForUser(100L, cancelReq, new CustomUserDetails(responderUser)));

        DispatchStatusUpdateRequest enRouteReq = new DispatchStatusUpdateRequest();
        enRouteReq.setDispatchStatus(DispatchStatus.EN_ROUTE);
        DispatchResponse resp = dispatchService.updateDispatchStatusForUser(100L, enRouteReq, new CustomUserDetails(responderUser));
        assertEquals(DispatchStatus.EN_ROUTE, resp.getDispatchStatus());
    }
}
