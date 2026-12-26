package com.drishtisuraksha.backend.analytics;

import com.drishtisuraksha.backend.analytics.service.AnalyticsService;
import com.drishtisuraksha.backend.analytics.service.ReportExportService;
import com.drishtisuraksha.backend.entity.*;
import com.drishtisuraksha.backend.enums.*;
import com.drishtisuraksha.backend.exception.BadRequestException;
import com.drishtisuraksha.backend.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.test.util.ReflectionTestUtils;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class AnalyticsAndReportUnitTest {

    private List<Incident> incidents;
    private List<AiDetection> detections;
    private List<DispatchRequest> dispatches;
    private AnalyticsService analyticsService;
    private ReportExportService exportService;

    @BeforeEach
    void setUp() {
        Camera cam = new Camera();
        cam.setId(1L);
        cam.setCameraCode("CAM-DEMO-001");

        Instant t0 = Instant.parse("2026-12-20T10:00:00Z");
        Incident verified = new Incident();
        verified.setId(1L);
        verified.setIncidentCode("DS-2026-0001");
        verified.setCamera(cam);
        verified.setIncidentType(IncidentType.FIRE);
        verified.setSeverity(IncidentSeverity.HIGH);
        verified.setIncidentStatus(IncidentStatus.VERIFIED);
        verified.setDetectedAt(t0);
        ReflectionTestUtils.setField(verified, "createdAt", t0);
        verified.setVerifiedAt(t0.plusSeconds(120));

        Incident falseAlarm = new Incident();
        falseAlarm.setId(2L);
        falseAlarm.setIncidentCode("DS-2026-0002");
        falseAlarm.setCamera(cam);
        falseAlarm.setIncidentType(IncidentType.SMOKE);
        falseAlarm.setSeverity(IncidentSeverity.LOW);
        falseAlarm.setIncidentStatus(IncidentStatus.FALSE_ALARM);
        falseAlarm.setDetectedAt(t0);
        ReflectionTestUtils.setField(falseAlarm, "createdAt", t0);
        falseAlarm.setVerifiedAt(t0.plusSeconds(60));
        falseAlarm.setResolvedAt(t0.plusSeconds(60));

        Incident pending = new Incident();
        pending.setId(3L);
        pending.setIncidentCode("DS-2026-0003");
        pending.setCamera(cam);
        pending.setIncidentType(IncidentType.ACCIDENT);
        pending.setSeverity(IncidentSeverity.MEDIUM);
        pending.setIncidentStatus(IncidentStatus.PENDING_VERIFICATION);
        pending.setDetectedAt(t0);
        ReflectionTestUtils.setField(pending, "createdAt", t0);

        incidents = new ArrayList<>(List.of(verified, falseAlarm, pending));

        AiDetection det = new AiDetection();
        det.setId(1L);
        det.setCamera(cam);
        det.setIncident(verified);
        det.setDetectionType("FIRE");
        det.setModelName("opencv-hsv");
        det.setConfidenceScore(new BigDecimal("0.8500"));
        det.setDetectedAt(t0);
        detections = new ArrayList<>(List.of(det));

        dispatches = new ArrayList<>();

        IncidentRepository incRepo = (IncidentRepository) Proxy.newProxyInstance(
                IncidentRepository.class.getClassLoader(), new Class[]{IncidentRepository.class},
                (p, m, a) -> "findAll".equals(m.getName()) ? new PageImpl<>(incidents) : null);
        AiDetectionRepository aiRepo = (AiDetectionRepository) Proxy.newProxyInstance(
                AiDetectionRepository.class.getClassLoader(), new Class[]{AiDetectionRepository.class},
                (p, m, a) -> "findAll".equals(m.getName()) ? new PageImpl<>(detections) : null);
        IncidentVerificationRepository verRepo = (IncidentVerificationRepository) Proxy.newProxyInstance(
                IncidentVerificationRepository.class.getClassLoader(), new Class[]{IncidentVerificationRepository.class},
                (p, m, a) -> "count".equals(m.getName()) ? 2L : null);
        DispatchRequestRepository dispRepo = (DispatchRequestRepository) Proxy.newProxyInstance(
                DispatchRequestRepository.class.getClassLoader(), new Class[]{DispatchRequestRepository.class},
                (p, m, a) -> "findAll".equals(m.getName()) ? new PageImpl<>(dispatches) : null);
        ResponseTeamRepository teamRepo = (ResponseTeamRepository) Proxy.newProxyInstance(
                ResponseTeamRepository.class.getClassLoader(), new Class[]{ResponseTeamRepository.class},
                (p, m, a) -> "countByAvailabilityStatus".equals(m.getName()) ? 1L : null);
        CameraRepository camRepo = (CameraRepository) Proxy.newProxyInstance(
                CameraRepository.class.getClassLoader(), new Class[]{CameraRepository.class},
                (p, m, a) -> "countByCameraStatus".equals(m.getName()) ? 1L : null);

        analyticsService = new AnalyticsService(incRepo, aiRepo, verRepo, dispRepo, teamRepo, camRepo);
        exportService = new ReportExportService(analyticsService, aiRepo, dispRepo, null);
    }

    @Test
    void falseAlarmRateExcludesPendingAndHandlesZeroDenominator() {
        Map<String, Object> fa = analyticsService.getFalseAlarmAnalytics(null, null);
        // 1 false alarm out of 2 reviewed (verified + falseAlarm; pending excluded) = 50.0%
        assertEquals(1, fa.get("totalFalseAlarms"));
        assertEquals(2L, fa.get("totalReviewedIncidents"));
        assertEquals(50.0, fa.get("falseAlarmRatePercent"));

        incidents.clear();
        Map<String, Object> emptyFa = analyticsService.getFalseAlarmAnalytics(null, null);
        assertEquals(0.0, emptyFa.get("falseAlarmRatePercent"));
    }

    @Test
    void verificationAndMissingResponseDurationsAreAccurate() {
        Map<String, Object> ver = analyticsService.getVerificationAnalytics(null, null);
        // (120 + 60) / 2 = 90.0s
        assertEquals(90.0, ver.get("averageVerificationSeconds"));

        Map<String, Object> disp = analyticsService.getDispatchAndResponseAnalytics(null, null);
        assertNull(disp.get("averageSimulatedResponseSeconds"));
    }

    @Test
    void confusionMatrixComputesMetricsAndHandlesZeroDivision() {
        Map<String, Object> res = analyticsService.evaluateConfusionMatrix(8, 2, 5, 5, "test", "ds1");
        assertEquals(0.8, res.get("precision"));
        assertEquals(0.6154, res.get("recall"));
        assertEquals(0.65, res.get("accuracy"));

        Map<String, Object> zero = analyticsService.evaluateConfusionMatrix(0, 0, 0, 0, "test", "empty");
        assertEquals(0.0, zero.get("precision"));
        assertEquals(0.0, zero.get("f1Score"));
    }

    @Test
    void invalidDateRangeThrowsBadRequest() {
        assertThrows(BadRequestException.class, () ->
                analyticsService.getOverview(LocalDate.of(2026, 12, 25), LocalDate.of(2026, 12, 20), null, null));
    }

    @Test
    void csvEscapingAndPdfExportWork() {
        assertEquals("\"a, \"\"b\"\"\"", ReportExportService.csv("a, \"b\""));

        byte[] csv = exportService.exportCsv("incidents", null, null, null, null, null);
        String csvText = new String(csv, StandardCharsets.UTF_8);
        assertTrue(csvText.contains("DS-2026-0001"));

        byte[] pdf = exportService.exportPdf("incidents", null, null, null, null, null);
        assertTrue(pdf.length > 100);
        assertEquals("%PDF-", new String(pdf, 0, 5, StandardCharsets.US_ASCII));
    }
}
