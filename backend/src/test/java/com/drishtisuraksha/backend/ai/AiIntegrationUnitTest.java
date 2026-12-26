package com.drishtisuraksha.backend.ai;

import com.drishtisuraksha.backend.ai.client.PythonAiClient;
import com.drishtisuraksha.backend.ai.dto.AiAnalysisSummaryDto;
import com.drishtisuraksha.backend.ai.dto.AiServiceStatusDto;
import com.drishtisuraksha.backend.ai.dto.PythonDetectionResultDto;
import com.drishtisuraksha.backend.ai.exception.AiServiceException;
import com.drishtisuraksha.backend.ai.exception.AiServiceUnavailableException;
import com.drishtisuraksha.backend.ai.service.AiDetectionProcessingService;
import com.drishtisuraksha.backend.ai.service.AiHealthService;
import com.drishtisuraksha.backend.ai.service.AiIntegrationService;
import com.drishtisuraksha.backend.entity.*;
import com.drishtisuraksha.backend.enums.CameraStatus;
import com.drishtisuraksha.backend.enums.IncidentStatus;
import com.drishtisuraksha.backend.enums.IncidentType;
import com.drishtisuraksha.backend.exception.BadRequestException;
import com.drishtisuraksha.backend.repository.AiDetectionRepository;
import com.drishtisuraksha.backend.repository.IncidentRepository;
import com.drishtisuraksha.backend.repository.ResponseHistoryRepository;
import com.drishtisuraksha.backend.service.AlertService;
import com.drishtisuraksha.backend.service.CameraService;
import com.drishtisuraksha.backend.util.IncidentCodeGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for Part 7 Java-Python AI Integration using lightweight Java stubs.
 */
class AiIntegrationUnitTest {

    private boolean pythonAvailable = true;
    private Incident existingOpenIncident = null;
    private final List<Incident> savedIncidents = new ArrayList<>();
    private final List<AiDetection> savedDetections = new ArrayList<>();
    private final AtomicReference<Boolean> pythonCalled = new AtomicReference<>(false);

    private AiDetectionProcessingService processingService;
    private AiHealthService aiHealthService;
    private AiIntegrationService integrationService;

    @BeforeEach
    void setUp() {
        savedIncidents.clear();
        savedDetections.clear();
        existingOpenIncident = null;
        pythonAvailable = true;
        pythonCalled.set(false);

        PythonAiClient stubClient = new PythonAiClient(null, "") {
            @Override
            public Map<String, Object> getHealth() {
                if (!pythonAvailable) {
                    throw new AiServiceUnavailableException("Connection refused");
                }
                return Map.of(
                        "status", "healthy",
                        "python_version", "3.11.9",
                        "models_loaded", 4,
                        "available_modules", List.of("object", "smoke_fire")
                );
            }

            @Override
            public List<PythonDetectionResultDto> analyzeImage(byte[] fileBytes, String filename, Long cameraId) {
                pythonCalled.set(true);
                return List.of(validDto("SMOKE", 0.80));
            }
        };

        AiDetectionRepository aiRepo = (AiDetectionRepository) Proxy.newProxyInstance(
                AiDetectionRepository.class.getClassLoader(),
                new Class[]{AiDetectionRepository.class},
                (proxy, method, args) -> {
                    if ("save".equals(method.getName())) {
                        AiDetection d = (AiDetection) args[0];
                        savedDetections.add(d);
                        return d;
                    }
                    return null;
                });

        IncidentRepository incRepo = (IncidentRepository) Proxy.newProxyInstance(
                IncidentRepository.class.getClassLoader(),
                new Class[]{IncidentRepository.class},
                (proxy, method, args) -> {
                    return switch (method.getName()) {
                        case "findFirstByCameraIdAndIncidentTypeAndIncidentStatusInAndDetectedAtAfterOrderByDetectedAtDesc" ->
                                Optional.ofNullable(existingOpenIncident);
                        case "count" -> (long) savedIncidents.size();
                        case "existsByIncidentCode" -> false;
                        case "save" -> {
                            Incident i = (Incident) args[0];
                            i.setId((long) (savedIncidents.size() + 1));
                            savedIncidents.add(i);
                            yield i;
                        }
                        default -> null;
                    };
                });

        ResponseHistoryRepository histRepo = (ResponseHistoryRepository) Proxy.newProxyInstance(
                ResponseHistoryRepository.class.getClassLoader(),
                new Class[]{ResponseHistoryRepository.class},
                (proxy, method, args) -> "save".equals(method.getName()) ? args[0] : null);

        CameraService stubCameraService = new CameraService(null) {
            @Override
            public Camera findEntityById(Long id) {
                return onlineCamera(id);
            }
        };

        AlertService stubAlertService = new AlertService(null) {
            @Override
            public EmergencyAlert createAlertForIncident(Incident incident, String alertType, String message) {
                return new EmergencyAlert();
            }
        };

        processingService = new AiDetectionProcessingService(
                aiRepo, incRepo, histRepo, stubCameraService, stubAlertService, new IncidentCodeGenerator()
        );
        ReflectionTestUtils.setField(processingService, "duplicateWindowSeconds", 120L);
        ReflectionTestUtils.setField(processingService, "lowConfidence", 0.30);
        ReflectionTestUtils.setField(processingService, "mediumConfidence", 0.50);
        ReflectionTestUtils.setField(processingService, "highConfidence", 0.70);
        ReflectionTestUtils.setField(processingService, "criticalConfidence", 0.90);

        aiHealthService = new AiHealthService(stubClient);
        integrationService = new AiIntegrationService(stubClient, processingService);
    }

    @Test
    void healthServiceReportsAvailableAndUnavailable() {
        AiServiceStatusDto up = aiHealthService.checkHealth();
        assertEquals("AVAILABLE", up.getAiServiceStatus());
        assertEquals("3.11.9", up.getPythonVersion());

        pythonAvailable = false;
        AiServiceStatusDto down = aiHealthService.checkHealth();
        assertEquals("UNAVAILABLE", down.getAiServiceStatus());
    }

    @Test
    void processingCreatesPendingVerificationIncidentAndNeverAutoVerifies() {
        AiAnalysisSummaryDto summary = processingService.processDetections(1L, List.of(validDto("SMOKE", 0.82)));

        assertEquals(1, summary.getSavedDetections());
        assertEquals(1, summary.getAssociatedIncidentCodes().size());
        assertFalse(summary.isIncidentVerified());
        assertTrue(summary.isHumanVerificationRequired());
        assertEquals(1, savedIncidents.size());
        assertEquals(IncidentStatus.PENDING_VERIFICATION, savedIncidents.get(0).getIncidentStatus());
    }

    @Test
    void duplicateDetectionReusesOpenIncidentWithinWindow() {
        Incident existing = new Incident();
        existing.setId(55L);
        existing.setIncidentCode("DS-2026-0055");
        existing.setIncidentType(IncidentType.SMOKE);
        existing.setIncidentStatus(IncidentStatus.PENDING_VERIFICATION);
        existingOpenIncident = existing;

        AiAnalysisSummaryDto summary = processingService.processDetections(1L, List.of(validDto("SMOKE", 0.78)));

        assertEquals(1, summary.getSavedDetections());
        assertEquals(List.of("DS-2026-0055"), summary.getAssociatedIncidentCodes());
        assertEquals(0, savedIncidents.size());
    }

    @Test
    void invalidConfidenceOrMissingFieldsAreRejected() {
        PythonDetectionResultDto badConf = validDto("SMOKE", 1.5);
        assertThrows(AiServiceException.class, () -> processingService.processDetections(null, List.of(badConf)));

        PythonDetectionResultDto missingType = validDto("", 0.5);
        assertThrows(AiServiceException.class, () -> processingService.processDetections(null, List.of(missingType)));
    }

    @Test
    void invalidUploadExtensionIsRejectedBeforeCallingPython() {
        MockMultipartFile txtFile = new MockMultipartFile("file", "../evil.txt", "text/plain", "data".getBytes());
        assertThrows(BadRequestException.class, () -> integrationService.analyzeImage(txtFile, 1L));
        assertFalse(pythonCalled.get());
    }

    private Camera onlineCamera(Long id) {
        Camera c = new Camera();
        c.setId(id);
        c.setCameraCode("CAM-DEMO-001");
        c.setLatitude(new BigDecimal("28.6139000"));
        c.setLongitude(new BigDecimal("77.2090000"));
        c.setCameraStatus(CameraStatus.ONLINE);
        return c;
    }

    private PythonDetectionResultDto validDto(String type, double conf) {
        PythonDetectionResultDto dto = new PythonDetectionResultDto();
        dto.setDetectionId("det-1");
        dto.setDetectionType(type);
        dto.setConfidence(conf);
        dto.setObservation("Possible smoke-like region");
        dto.setModelName("opencv-hsv-smoke-fire-baseline");
        dto.setTimestamp(Instant.now().toString());
        dto.setHumanVerificationRequired(true);
        dto.setIncidentVerified(false);
        return dto;
    }
}
