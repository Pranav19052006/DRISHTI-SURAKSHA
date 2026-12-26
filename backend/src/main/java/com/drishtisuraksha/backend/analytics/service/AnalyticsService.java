package com.drishtisuraksha.backend.analytics.service;

import com.drishtisuraksha.backend.entity.*;
import com.drishtisuraksha.backend.enums.*;
import com.drishtisuraksha.backend.exception.BadRequestException;
import com.drishtisuraksha.backend.repository.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;

@Service
public class AnalyticsService {

    private static final List<IncidentStatus> ACTIVE_STATUSES = List.of(
            IncidentStatus.VERIFIED,
            IncidentStatus.DISPATCH_REQUESTED,
            IncidentStatus.TEAM_ASSIGNED,
            IncidentStatus.RESPONSE_IN_PROGRESS
    );

    private final IncidentRepository incidentRepository;
    private final AiDetectionRepository aiDetectionRepository;
    private final IncidentVerificationRepository verificationRepository;
    private final DispatchRequestRepository dispatchRepository;
    private final ResponseTeamRepository teamRepository;
    private final CameraRepository cameraRepository;

    public AnalyticsService(
            IncidentRepository incidentRepository,
            AiDetectionRepository aiDetectionRepository,
            IncidentVerificationRepository verificationRepository,
            DispatchRequestRepository dispatchRepository,
            ResponseTeamRepository teamRepository,
            CameraRepository cameraRepository
    ) {
        this.incidentRepository = incidentRepository;
        this.aiDetectionRepository = aiDetectionRepository;
        this.verificationRepository = verificationRepository;
        this.dispatchRepository = dispatchRepository;
        this.teamRepository = teamRepository;
        this.cameraRepository = cameraRepository;
    }

    public void validateDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new BadRequestException("startDate must not be after endDate.");
        }
    }

    @Transactional(readOnly = true)
    public List<Incident> loadFilteredIncidents(
            LocalDate startDate,
            LocalDate endDate,
            IncidentType category,
            IncidentSeverity severity,
            IncidentStatus status
    ) {
        validateDateRange(startDate, endDate);
        Instant start = startDate != null ? startDate.atStartOfDay(ZoneOffset.UTC).toInstant() : null;
        Instant end = endDate != null ? endDate.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant() : null;

        return incidentRepository.findAll(PageRequest.of(0, 1000)).getContent().stream()
                .filter(i -> start == null || !i.getDetectedAt().isBefore(start))
                .filter(i -> end == null || i.getDetectedAt().isBefore(end))
                .filter(i -> category == null || i.getIncidentType() == category)
                .filter(i -> severity == null || i.getSeverity() == severity)
                .filter(i -> status == null || i.getIncidentStatus() == status)
                .toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getOverview(
            LocalDate startDate, LocalDate endDate, IncidentType category, IncidentSeverity severity
    ) {
        List<Incident> list = loadFilteredIncidents(startDate, endDate, category, severity, null);
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("totalIncidents", list.size());
        map.put("pendingVerification", list.stream().filter(i -> i.getIncidentStatus() == IncidentStatus.PENDING_VERIFICATION).count());
        map.put("verifiedIncidents", list.stream().filter(i -> i.getIncidentStatus() == IncidentStatus.VERIFIED).count());
        map.put("falseAlarms", list.stream().filter(i -> i.getIncidentStatus() == IncidentStatus.FALSE_ALARM).count());
        map.put("activeIncidents", list.stream().filter(i -> ACTIVE_STATUSES.contains(i.getIncidentStatus())).count());
        map.put("resolvedIncidents", list.stream().filter(i -> i.getIncidentStatus() == IncidentStatus.RESOLVED).count());
        map.put("criticalIncidents", list.stream().filter(i -> i.getSeverity() == IncidentSeverity.CRITICAL).count());
        map.put("highSeverityIncidents", list.stream().filter(i -> i.getSeverity() == IncidentSeverity.HIGH).count());
        map.put("onlineCameras", cameraRepository.countByCameraStatus(CameraStatus.ONLINE));
        map.put("availableResponseTeams", teamRepository.countByAvailabilityStatus(TeamAvailability.AVAILABLE));
        return map;
    }

    @Transactional(readOnly = true)
    public Map<String, Long> getIncidentTrends(
            int days, LocalDate startDate, LocalDate endDate, IncidentType category, IncidentSeverity severity
    ) {
        LocalDate effectiveEnd = endDate != null ? endDate : LocalDate.now(ZoneOffset.UTC);
        LocalDate effectiveStart = startDate != null ? startDate : effectiveEnd.minusDays(Math.max(1, days) - 1L);
        List<Incident> list = loadFilteredIncidents(effectiveStart, effectiveEnd, category, severity, null);

        Map<String, Long> buckets = new LinkedHashMap<>();
        for (LocalDate d = effectiveStart; !d.isAfter(effectiveEnd); d = d.plusDays(1)) {
            buckets.put(d.toString(), 0L);
        }
        for (Incident inc : list) {
            String day = inc.getDetectedAt().atZone(ZoneOffset.UTC).toLocalDate().toString();
            buckets.computeIfPresent(day, (k, v) -> v + 1);
        }
        return buckets;
    }

    @Transactional(readOnly = true)
    public Map<String, Long> getCategoryDistribution(LocalDate startDate, LocalDate endDate) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (Incident inc : loadFilteredIncidents(startDate, endDate, null, null, null)) {
            counts.merge(inc.getIncidentType().name(), 1L, Long::sum);
        }
        return counts;
    }

    @Transactional(readOnly = true)
    public Map<String, Long> getSeverityDistribution(LocalDate startDate, LocalDate endDate) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (Incident inc : loadFilteredIncidents(startDate, endDate, null, null, null)) {
            counts.merge(inc.getSeverity().name(), 1L, Long::sum);
        }
        return counts;
    }

    @Transactional(readOnly = true)
    public Map<String, Long> getStatusDistribution(LocalDate startDate, LocalDate endDate) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (Incident inc : loadFilteredIncidents(startDate, endDate, null, null, null)) {
            counts.merge(inc.getIncidentStatus().name(), 1L, Long::sum);
        }
        return counts;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getAiDetectionSummary(LocalDate startDate, LocalDate endDate) {
        validateDateRange(startDate, endDate);
        Instant start = startDate != null ? startDate.atStartOfDay(ZoneOffset.UTC).toInstant() : null;
        Instant end = endDate != null ? endDate.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant() : null;

        List<AiDetection> detections = aiDetectionRepository.findAll(PageRequest.of(0, 1000)).getContent().stream()
                .filter(d -> start == null || !d.getDetectedAt().isBefore(start))
                .filter(d -> end == null || d.getDetectedAt().isBefore(end))
                .toList();

        Map<String, Long> byCategory = new LinkedHashMap<>();
        Map<String, Long> byCamera = new LinkedHashMap<>();
        long associated = 0;

        for (AiDetection d : detections) {
            byCategory.merge(d.getDetectionType(), 1L, Long::sum);
            byCamera.merge(d.getCamera().getCameraCode(), 1L, Long::sum);
            if (d.getIncident() != null) associated++;
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("totalDetections", detections.size());
        res.put("associatedWithIncidents", associated);
        res.put("byCategory", byCategory);
        res.put("byCamera", byCamera);
        return res;
    }

    @Transactional(readOnly = true)
    public Map<String, Long> getAiConfidenceDistribution(LocalDate startDate, LocalDate endDate) {
        validateDateRange(startDate, endDate);
        Map<String, Long> buckets = new LinkedHashMap<>();
        buckets.put("0.00-0.29", 0L);
        buckets.put("0.30-0.49", 0L);
        buckets.put("0.50-0.69", 0L);
        buckets.put("0.70-0.89", 0L);
        buckets.put("0.90-1.00", 0L);

        for (AiDetection d : aiDetectionRepository.findAll(PageRequest.of(0, 1000)).getContent()) {
            double c = d.getConfidenceScore().doubleValue();
            if (c < 0.30) buckets.merge("0.00-0.29", 1L, Long::sum);
            else if (c < 0.50) buckets.merge("0.30-0.49", 1L, Long::sum);
            else if (c < 0.70) buckets.merge("0.50-0.69", 1L, Long::sum);
            else if (c < 0.90) buckets.merge("0.70-0.89", 1L, Long::sum);
            else buckets.merge("0.90-1.00", 1L, Long::sum);
        }
        return buckets;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getFalseAlarmAnalytics(LocalDate startDate, LocalDate endDate) {
        List<Incident> all = loadFilteredIncidents(startDate, endDate, null, null, null);
        List<Incident> falseAlarms = all.stream()
                .filter(i -> i.getIncidentStatus() == IncidentStatus.FALSE_ALARM)
                .toList();
        long totalReviewed = all.stream()
                .filter(i -> i.getIncidentStatus() != IncidentStatus.DETECTED
                        && i.getIncidentStatus() != IncidentStatus.PENDING_VERIFICATION)
                .count();

        double rate = totalReviewed > 0 ? (falseAlarms.size() * 100.0) / totalReviewed : 0.0;
        Map<String, Long> byCategory = new LinkedHashMap<>();
        Map<String, Long> byCamera = new LinkedHashMap<>();
        for (Incident fa : falseAlarms) {
            byCategory.merge(fa.getIncidentType().name(), 1L, Long::sum);
            byCamera.merge(fa.getCamera().getCameraCode(), 1L, Long::sum);
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("totalFalseAlarms", falseAlarms.size());
        res.put("totalReviewedIncidents", totalReviewed);
        res.put("falseAlarmRatePercent", Math.round(rate * 100.0) / 100.0);
        res.put("formula", "False Alarm Count / Total Reviewed Incidents (excluding pending) * 100");
        res.put("byCategory", byCategory);
        res.put("byCamera", byCamera);
        return res;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getVerificationAnalytics(LocalDate startDate, LocalDate endDate) {
        List<Incident> all = loadFilteredIncidents(startDate, endDate, null, null, null);
        List<Long> durationsSec = all.stream()
                .filter(i -> i.getVerifiedAt() != null && i.getCreatedAt() != null && !i.getVerifiedAt().isBefore(i.getCreatedAt()))
                .map(i -> Duration.between(i.getCreatedAt(), i.getVerifiedAt()).getSeconds())
                .toList();

        Double avgSec = durationsSec.isEmpty() ? null : durationsSec.stream().mapToLong(Long::longValue).average().orElse(0.0);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("totalVerificationDecisions", verificationRepository.count());
        res.put("verifiedIncidents", all.stream().filter(i -> i.getVerifiedAt() != null && i.getIncidentStatus() != IncidentStatus.FALSE_ALARM).count());
        res.put("falseAlarms", all.stream().filter(i -> i.getIncidentStatus() == IncidentStatus.FALSE_ALARM).count());
        res.put("pendingVerification", all.stream().filter(i -> i.getIncidentStatus() == IncidentStatus.PENDING_VERIFICATION).count());
        res.put("averageVerificationSeconds", avgSec != null ? Math.round(avgSec * 10.0) / 10.0 : null);
        return res;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getDispatchAndResponseAnalytics(LocalDate startDate, LocalDate endDate) {
        List<DispatchRequest> dispatches = dispatchRepository.findAll(PageRequest.of(0, 1000)).getContent();
        List<Incident> incidents = loadFilteredIncidents(startDate, endDate, null, null, null);

        List<Long> dispatchDurations = dispatches.stream()
                .filter(d -> d.getAssignedAt() != null && d.getCompletedAt() != null && !d.getCompletedAt().isBefore(d.getAssignedAt()))
                .map(d -> Duration.between(d.getAssignedAt(), d.getCompletedAt()).getSeconds())
                .toList();

        List<Long> resolutionDurations = incidents.stream()
                .filter(i -> i.getResolvedAt() != null && i.getCreatedAt() != null && !i.getResolvedAt().isBefore(i.getCreatedAt()))
                .map(i -> Duration.between(i.getCreatedAt(), i.getResolvedAt()).getSeconds())
                .toList();

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("totalDispatches", dispatches.size());
        res.put("activeDispatches", dispatches.stream().filter(d -> d.getDispatchStatus() != DispatchStatus.COMPLETED && d.getDispatchStatus() != DispatchStatus.CANCELLED).count());
        res.put("completedDispatches", dispatches.stream().filter(d -> d.getDispatchStatus() == DispatchStatus.COMPLETED).count());
        res.put("cancelledDispatches", dispatches.stream().filter(d -> d.getDispatchStatus() == DispatchStatus.CANCELLED).count());
        res.put("averageSimulatedResponseSeconds", dispatchDurations.isEmpty() ? null : Math.round(dispatchDurations.stream().mapToLong(Long::longValue).average().orElse(0.0)));
        res.put("averageResolutionSeconds", resolutionDurations.isEmpty() ? null : Math.round(resolutionDurations.stream().mapToLong(Long::longValue).average().orElse(0.0)));
        return res;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getResponseTeamAnalytics() {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("availableTeams", teamRepository.countByAvailabilityStatus(TeamAvailability.AVAILABLE));
        res.put("busyTeams", teamRepository.countByAvailabilityStatus(TeamAvailability.BUSY));
        res.put("offlineTeams", teamRepository.countByAvailabilityStatus(TeamAvailability.OFFLINE));
        return res;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getCameraAnalytics() {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("totalCameras", cameraRepository.count());
        res.put("onlineCameras", cameraRepository.countByCameraStatus(CameraStatus.ONLINE));
        res.put("offlineCameras", cameraRepository.countByCameraStatus(CameraStatus.OFFLINE));
        res.put("maintenanceCameras", cameraRepository.countByCameraStatus(CameraStatus.MAINTENANCE));
        res.put("historicalUptimeNote", "Historical camera status-change logs are not stored; current status snapshot shown.");
        return res;
    }

    public Map<String, Object> evaluateConfusionMatrix(long tp, long fp, long tn, long fn, String modelName, String datasetId) {
        if (tp < 0 || fp < 0 || tn < 0 || fn < 0) {
            throw new BadRequestException("Confusion matrix counts must be non-negative.");
        }
        double precision = (tp + fp) > 0 ? (double) tp / (tp + fp) : 0.0;
        double recall = (tp + fn) > 0 ? (double) tp / (tp + fn) : 0.0;
        double f1 = (precision + recall) > 0 ? (2.0 * precision * recall) / (precision + recall) : 0.0;
        long total = tp + fp + tn + fn;
        double accuracy = total > 0 ? (double) (tp + tn) / total : 0.0;

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("modelName", modelName);
        res.put("datasetId", datasetId);
        res.put("isExperimental", true);
        res.put("evaluatedAt", Instant.now().toString());
        res.put("precision", round4(precision));
        res.put("recall", round4(recall));
        res.put("f1Score", round4(f1));
        res.put("accuracy", round4(accuracy));
        return res;
    }

    private double round4(double val) {
        return Math.round(val * 10000.0) / 10000.0;
    }
}
