package com.drishtisuraksha.backend.calling;

import com.drishtisuraksha.backend.entity.EmergencyCallLog;
import com.drishtisuraksha.backend.entity.EmergencyContact;
import com.drishtisuraksha.backend.entity.Incident;
import com.drishtisuraksha.backend.entity.SystemLog;
import com.drishtisuraksha.backend.entity.User;
import com.drishtisuraksha.backend.enums.*;
import com.drishtisuraksha.backend.exception.BadRequestException;
import com.drishtisuraksha.backend.exception.DuplicateResourceException;
import com.drishtisuraksha.backend.repository.EmergencyCallLogRepository;
import com.drishtisuraksha.backend.repository.SystemLogRepository;
import com.drishtisuraksha.backend.security.CustomUserDetails;
import com.drishtisuraksha.backend.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for Emergency Classification Routing, Human Verification Gate,
 * Duplicate Call Prevention, Retry Limits, and TEST_MODE Call Logging.
 */
class EmergencyCallingUnitTest {

    private Incident incident;
    private User operatorUser;
    private final List<EmergencyCallLog> savedLogs = new ArrayList<>();
    private EmergencyClassificationService classificationService;
    private TelephonyCallService telephonyCallService;

    @BeforeEach
    void setUp() {
        savedLogs.clear();

        operatorUser = new User();
        operatorUser.setId(10L);
        operatorUser.setFullName("Test Operator");
        operatorUser.setEmail("operator@drishti.local");
        operatorUser.setPasswordHash("hashed");
        operatorUser.setRole(UserRole.OPERATOR);
        operatorUser.setAccountStatus(AccountStatus.ACTIVE);

        incident = new Incident();
        incident.setId(100L);
        incident.setIncidentCode("INC-TEST-100");
        incident.setIncidentType(IncidentType.SUSPECTED_PHYSICAL_ALTERCATION);
        incident.setSeverity(IncidentSeverity.HIGH);
        incident.setIncidentStatus(IncidentStatus.PENDING_VERIFICATION);

        EmergencyContactService contactServiceStub = new EmergencyContactService(null, null, null, null) {
            @Override
            public EmergencyContact getByCategory(EmergencyContactCategory category) {
                EmergencyContact c = new EmergencyContact();
                c.setId(1L);
                c.setContactCategory(category);
                c.setContactName("Test " + category.name());
                c.setPhoneNumber("8271934776");
                c.setActive(true);
                return c;
            }
        };

        classificationService = new EmergencyClassificationService(contactServiceStub);

        IncidentService incidentServiceStub = new IncidentService(null, null, null, null, null, null, null) {
            @Override
            public Incident findEntityById(Long id) {
                return incident;
            }
        };

        UserService userServiceStub = new UserService(null, null) {
            @Override
            public User findEntityById(Long id) {
                return operatorUser;
            }
        };

        EmergencyCallLogRepository callLogRepo = (EmergencyCallLogRepository) Proxy.newProxyInstance(
                EmergencyCallLogRepository.class.getClassLoader(),
                new Class[]{EmergencyCallLogRepository.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "existsByIncidentIdAndCallStatusIn" -> {
                        Long id = (Long) args[0];
                        @SuppressWarnings("unchecked")
                        List<CallStatus> statuses = (List<CallStatus>) args[1];
                        yield savedLogs.stream().anyMatch(l ->
                                l.getIncident() != null
                                        && l.getIncident().getId().equals(id)
                                        && statuses.contains(l.getCallStatus()));
                    }
                    case "countByIncidentId" -> {
                        Long id = (Long) args[0];
                        yield savedLogs.stream().filter(l ->
                                l.getIncident() != null && l.getIncident().getId().equals(id)).count();
                    }
                    case "save" -> {
                        EmergencyCallLog log = (EmergencyCallLog) args[0];
                        if (log.getId() == null) log.setId((long) (savedLogs.size() + 1));
                        savedLogs.add(log);
                        yield log;
                    }
                    case "findByIncidentIdOrderByAttemptedAtDesc" -> {
                        Long id = (Long) args[0];
                        yield savedLogs.stream().filter(l ->
                                l.getIncident() != null && l.getIncident().getId().equals(id)).toList();
                    }
                    default -> null;
                }
        );

        SystemLogRepository systemLogRepo = (SystemLogRepository) Proxy.newProxyInstance(
                SystemLogRepository.class.getClassLoader(),
                new Class[]{SystemLogRepository.class},
                (proxy, method, args) -> "save".equals(method.getName()) ? (SystemLog) args[0] : null
        );

        telephonyCallService = new TelephonyCallService(
                callLogRepo,
                incidentServiceStub,
                classificationService,
                contactServiceStub,
                userServiceStub,
                systemLogRepo
        );
    }

    @Test
    void classificationRoutesKnifeFireAndAccidentCorrectly() {
        assertEquals(EmergencyContactCategory.POLICE, classificationService.routeDetectionType("KNIFE_LIKE_OBJECT"));
        assertEquals(EmergencyContactCategory.FIRE_SERVICE, classificationService.routeDetectionType("FIRE"));
        assertEquals(EmergencyContactCategory.FIRE_SERVICE, classificationService.routeDetectionType("SMOKE"));
        assertEquals(EmergencyContactCategory.AMBULANCE, classificationService.routeDetectionType("POSSIBLE_ACCIDENT_INDICATOR"));

        assertEquals(EmergencyContactCategory.POLICE, classificationService.routeCategory(IncidentType.SUSPECTED_PHYSICAL_ALTERCATION));
        assertEquals(EmergencyContactCategory.FIRE_SERVICE, classificationService.routeCategory(IncidentType.FIRE));
        assertEquals(EmergencyContactCategory.AMBULANCE, classificationService.routeCategory(IncidentType.ACCIDENT));
    }

    @Test
    void rejectsCallWhenIncidentIsNotHumanVerified() {
        CustomUserDetails actor = new CustomUserDetails(operatorUser);
        incident.setIncidentStatus(IncidentStatus.PENDING_VERIFICATION);
        assertThrows(BadRequestException.class, () -> telephonyCallService.initiateIncidentCall(100L, false, actor));

        incident.setIncidentStatus(IncidentStatus.FALSE_ALARM);
        assertThrows(BadRequestException.class, () -> telephonyCallService.initiateIncidentCall(100L, false, actor));
        assertTrue(savedLogs.isEmpty());
    }

    @Test
    void initiatesSimulatedCallOnceVerifiedAndPreventsDuplicates() {
        CustomUserDetails actor = new CustomUserDetails(operatorUser);
        incident.setIncidentStatus(IncidentStatus.VERIFIED);

        Map<String, Object> result = telephonyCallService.initiateIncidentCall(100L, false, actor);
        assertEquals(CallStatus.SIMULATED_SUCCESS, result.get("callStatus"));
        assertEquals(EmergencyContactCategory.POLICE, result.get("contactCategory"));
        assertEquals("8271934776", result.get("contactNumber"));
        assertEquals(1, savedLogs.size());

        assertThrows(DuplicateResourceException.class, () -> telephonyCallService.initiateIncidentCall(100L, false, actor));
    }

    @Test
    void enforcesMaxThreeRetryAttemptsPerIncident() {
        CustomUserDetails actor = new CustomUserDetails(operatorUser);
        incident.setIncidentStatus(IncidentStatus.VERIFIED);

        telephonyCallService.initiateIncidentCall(100L, false, actor);
        telephonyCallService.initiateIncidentCall(100L, true, actor);
        telephonyCallService.initiateIncidentCall(100L, true, actor);
        assertEquals(3, savedLogs.size());

        assertThrows(BadRequestException.class, () -> telephonyCallService.initiateIncidentCall(100L, true, actor));
    }
}
