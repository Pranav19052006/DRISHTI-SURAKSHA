package com.drishtisuraksha.backend.map;

import com.drishtisuraksha.backend.dto.request.SimulateLocationRequest;
import com.drishtisuraksha.backend.dto.response.AlertResponse;
import com.drishtisuraksha.backend.dto.response.IncidentResponse;
import com.drishtisuraksha.backend.entity.*;
import com.drishtisuraksha.backend.enums.*;
import com.drishtisuraksha.backend.realtime.RealtimeEventService;
import com.drishtisuraksha.backend.realtime.WebSocketAuthChannelInterceptor;
import com.drishtisuraksha.backend.repository.*;
import com.drishtisuraksha.backend.security.CustomUserDetails;
import com.drishtisuraksha.backend.security.CustomUserDetailsService;
import com.drishtisuraksha.backend.security.JwtService;
import com.drishtisuraksha.backend.security.TokenRevocationService;
import com.drishtisuraksha.backend.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.messaging.Message;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.access.AccessDeniedException;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for Part 9 Emergency Map, Location Simulation, Notifications, and WebSocket Auth.
 */
class MapAndNotificationUnitTest {

    private MapService mapService;
    private LocationService locationService;
    private NotificationService notificationService;
    private WebSocketAuthChannelInterceptor wsInterceptor;
    private final List<String> emittedEvents = new ArrayList<>();
    private ResponseTeam demoTeam;
    private EmergencyAlert operatorAlert;
    private EmergencyAlert adminOnlyAlert;

    @BeforeEach
    void setUp() {
        emittedEvents.clear();

        Camera cam = new Camera();
        cam.setId(1L);
        cam.setCameraCode("CAM-DEMO-001");
        cam.setCameraName("Demo Cam");
        cam.setLocationName("Demo Sector");
        cam.setLatitude(new BigDecimal("28.6139000"));
        cam.setLongitude(new BigDecimal("77.2090000"));
        cam.setCameraStatus(CameraStatus.ONLINE);

        Incident activeInc = new Incident();
        activeInc.setId(1L);
        activeInc.setIncidentCode("DS-2026-0001");
        activeInc.setCamera(cam);
        activeInc.setIncidentType(IncidentType.FIRE);
        activeInc.setSeverity(IncidentSeverity.HIGH);
        activeInc.setLatitude(cam.getLatitude());
        activeInc.setLongitude(cam.getLongitude());
        activeInc.setIncidentStatus(IncidentStatus.VERIFIED);

        Incident falseInc = new Incident();
        falseInc.setId(2L);
        falseInc.setIncidentCode("DS-2026-0002");
        falseInc.setCamera(cam);
        falseInc.setIncidentType(IncidentType.SMOKE);
        falseInc.setSeverity(IncidentSeverity.LOW);
        falseInc.setLatitude(cam.getLatitude());
        falseInc.setLongitude(cam.getLongitude());
        falseInc.setIncidentStatus(IncidentStatus.FALSE_ALARM);

        demoTeam = new ResponseTeam();
        demoTeam.setId(1L);
        demoTeam.setTeamName("Demo Fire Unit");
        demoTeam.setTeamType(TeamType.FIRE_BRIGADE);
        demoTeam.setContactNumber("+91-90000-10002");
        demoTeam.setAvailabilityStatus(TeamAvailability.AVAILABLE);
        demoTeam.setCurrentLatitude(new BigDecimal("28.6139000"));
        demoTeam.setCurrentLongitude(new BigDecimal("77.2090000"));

        operatorAlert = new EmergencyAlert();
        operatorAlert.setId(10L);
        operatorAlert.setIncident(activeInc);
        operatorAlert.setAlertType("VERIFICATION_REQUIRED");
        operatorAlert.setMessage("Operator alert");
        operatorAlert.setRecipientRole(UserRole.OPERATOR);
        operatorAlert.setAlertStatus(AlertStatus.SENT);

        adminOnlyAlert = new EmergencyAlert();
        adminOnlyAlert.setId(11L);
        adminOnlyAlert.setIncident(activeInc);
        adminOnlyAlert.setAlertType("ADMIN_AUDIT");
        adminOnlyAlert.setMessage("Admin alert");
        adminOnlyAlert.setRecipientRole(UserRole.ADMIN);
        adminOnlyAlert.setAlertStatus(AlertStatus.SENT);

        IncidentRepository incRepo = (IncidentRepository) Proxy.newProxyInstance(
                IncidentRepository.class.getClassLoader(),
                new Class[]{IncidentRepository.class},
                (p, m, a) -> switch (m.getName()) {
                    case "findAll" -> new PageImpl<>(List.of(activeInc, falseInc));
                    case "findById" -> Optional.of(activeInc);
                    default -> null;
                });

        CameraRepository camRepo = (CameraRepository) Proxy.newProxyInstance(
                CameraRepository.class.getClassLoader(),
                new Class[]{CameraRepository.class},
                (p, m, a) -> "findAll".equals(m.getName()) ? new PageImpl<>(List.of(cam)) : null);

        ResponseTeamRepository teamRepo = (ResponseTeamRepository) Proxy.newProxyInstance(
                ResponseTeamRepository.class.getClassLoader(),
                new Class[]{ResponseTeamRepository.class},
                (p, m, a) -> switch (m.getName()) {
                    case "findAll" -> new PageImpl<>(List.of(demoTeam));
                    case "save" -> a[0];
                    default -> null;
                });

        DispatchRequestRepository dispRepo = (DispatchRequestRepository) Proxy.newProxyInstance(
                DispatchRequestRepository.class.getClassLoader(),
                new Class[]{DispatchRequestRepository.class},
                (p, m, a) -> "findAll".equals(m.getName()) ? new PageImpl<>(List.of()) : null);

        EmergencyAlertRepository alertRepo = (EmergencyAlertRepository) Proxy.newProxyInstance(
                EmergencyAlertRepository.class.getClassLoader(),
                new Class[]{EmergencyAlertRepository.class},
                (p, m, a) -> switch (m.getName()) {
                    case "findById" -> {
                        Long id = (Long) a[0];
                        yield id == 10L ? Optional.of(operatorAlert) : Optional.of(adminOnlyAlert);
                    }
                    case "save" -> a[0];
                    case "countByRecipientRoleAndAlertStatusNot" -> 1L;
                    default -> null;
                });

        mapService = new MapService(incRepo, camRepo, teamRepo, dispRepo);

        RealtimeEventService stubRealtime = new RealtimeEventService(null) {
            @Override
            public void publishMapEvent(String eventType, String incidentCode, Map<String, Object> data) {
                emittedEvents.add(eventType);
            }
        };

        CameraService camSvc = new CameraService(null) { @Override public Camera findEntityById(Long id) { return cam; } };
        IncidentService incSvc = new IncidentService(incRepo, null, null, camSvc, null, null, null) {
            @Override public Incident findEntityById(Long id) { return activeInc; }
        };
        ResponseTeamService teamSvc = new ResponseTeamService(teamRepo, dispRepo) {
            @Override public ResponseTeam findEntityById(Long id) { return demoTeam; }
        };

        locationService = new LocationService(camSvc, incSvc, teamSvc, teamRepo, stubRealtime);
        notificationService = new NotificationService(alertRepo);
        wsInterceptor = new WebSocketAuthChannelInterceptor(
                new JwtService("DrishtiSurakshaTestSecretKeyAtLeast32BytesLong!", 900),
                new TokenRevocationService(),
                new CustomUserDetailsService(null)
        );
    }

    @Test
    void mapExcludesFalseAlarmsByDefaultAndIncludesWhenRequested() {
        List<IncidentResponse> defaultList = mapService.getMapIncidents(false, null, null, null);
        assertEquals(1, defaultList.size());
        assertEquals("DS-2026-0001", defaultList.get(0).getIncidentCode());

        List<IncidentResponse> allList = mapService.getMapIncidents(true, null, null, null);
        assertEquals(2, allList.size());
    }

    @Test
    void simulatedMovementUpdatesCoordinatesAndEmitsWebSocketEvent() {
        SimulateLocationRequest req = new SimulateLocationRequest();
        req.setTeamId(1L);
        Map<String, Object> updated = locationService.simulateTeamMovement(req);

        assertEquals("SIMULATED_DEMONSTRATION", updated.get("locationSource"));
        assertTrue(emittedEvents.contains("TEAM_LOCATION_UPDATED"));
    }

    @Test
    void notificationRoleAccessControlAndReadStatusWork() {
        User op = new User();
        op.setId(2L);
        op.setEmail("op@demo.local");
        op.setPasswordHash("x");
        op.setRole(UserRole.OPERATOR);
        op.setAccountStatus(AccountStatus.ACTIVE);
        CustomUserDetails opDetails = new CustomUserDetails(op);

        AlertResponse readResp = notificationService.markAsRead(10L, opDetails);
        assertEquals(AlertStatus.ACKNOWLEDGED, readResp.getAlertStatus());

        assertThrows(AccessDeniedException.class, () -> notificationService.getNotificationById(11L, opDetails));
    }

    @Test
    void webSocketConnectWithoutJwtIsRejected() {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        Message<byte[]> msg = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
        assertThrows(AccessDeniedException.class, () -> wsInterceptor.preSend(msg, null));
    }
}
