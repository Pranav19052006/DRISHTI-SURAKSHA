package com.drishtisuraksha.backend.ai.service;

import com.drishtisuraksha.backend.ai.dto.AiAnalysisSummaryDto;
import com.drishtisuraksha.backend.ai.dto.PythonDetectionResultDto;
import com.drishtisuraksha.backend.ai.exception.AiServiceException;
import com.drishtisuraksha.backend.entity.*;
import com.drishtisuraksha.backend.enums.*;
import com.drishtisuraksha.backend.exception.BadRequestException;
import com.drishtisuraksha.backend.repository.AiDetectionRepository;
import com.drishtisuraksha.backend.repository.IncidentRepository;
import com.drishtisuraksha.backend.repository.ResponseHistoryRepository;
import com.drishtisuraksha.backend.service.AlertService;
import com.drishtisuraksha.backend.service.CameraService;
import com.drishtisuraksha.backend.service.TelephonyCallService;
import com.drishtisuraksha.backend.util.IncidentCodeGenerator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.*;

/**
 * Processes raw Python AI observations, persists AiDetection records, and
 * creates or groups suspected incidents in PENDING_VERIFICATION status.
 * AI detections never verify incidents or trigger dispatch automatically.
 */
@Service
public class AiDetectionProcessingService {

    private static final List<IncidentStatus> OPEN_INCIDENT_STATUSES = List.of(
            IncidentStatus.DETECTED,
            IncidentStatus.PENDING_VERIFICATION,
            IncidentStatus.VERIFIED,
            IncidentStatus.DISPATCH_REQUESTED,
            IncidentStatus.TEAM_ASSIGNED,
            IncidentStatus.RESPONSE_IN_PROGRESS
    );

    private final AiDetectionRepository aiDetectionRepository;
    private final IncidentRepository incidentRepository;
    private final ResponseHistoryRepository responseHistoryRepository;
    private final CameraService cameraService;
    private final AlertService alertService;
    private final TelephonyCallService telephonyCallService;
    private final IncidentCodeGenerator codeGenerator;

    @Value("${drishti.ai.duplicate-window-seconds:120}")
    private long duplicateWindowSeconds;

    @Value("${drishti.ai.confidence.low:0.30}")
    private double lowConfidence;

    @Value("${drishti.ai.confidence.medium:0.50}")
    private double mediumConfidence;

    @Value("${drishti.ai.confidence.high:0.70}")
    private double highConfidence;

    @Value("${drishti.ai.confidence.critical:0.90}")
    private double criticalConfidence;

    public AiDetectionProcessingService(
            AiDetectionRepository aiDetectionRepository,
            IncidentRepository incidentRepository,
            ResponseHistoryRepository responseHistoryRepository,
            CameraService cameraService,
            AlertService alertService,
            TelephonyCallService telephonyCallService,
            IncidentCodeGenerator codeGenerator
    ) {
        this.aiDetectionRepository = aiDetectionRepository;
        this.incidentRepository = incidentRepository;
        this.responseHistoryRepository = responseHistoryRepository;
        this.cameraService = cameraService;
        this.alertService = alertService;
        this.telephonyCallService = telephonyCallService;
        this.codeGenerator = codeGenerator;
    }

    @Transactional
    public AiAnalysisSummaryDto processDetections(Long cameraId, List<PythonDetectionResultDto> results) {
        Camera camera = null;
        if (cameraId != null) {
            camera = cameraService.findEntityById(cameraId);
            if (camera.getCameraStatus() != CameraStatus.ONLINE) {
                throw new BadRequestException("Cannot process AI detections for non-ONLINE camera: " + camera.getCameraCode());
            }
        }

        AiAnalysisSummaryDto summary = new AiAnalysisSummaryDto();
        summary.setCameraId(cameraId);
        summary.setTotalObservations(results.size());
        summary.setObservations(results);

        Set<String> linkedCodes = new LinkedHashSet<>();
        int savedCount = 0;

        for (PythonDetectionResultDto dto : results) {
            validateResult(dto);

            if (camera == null) {
                continue;
            }

            Instant detectedAt = parseTimestamp(dto.getTimestamp());
            Incident linkedIncident = resolveOrCreateSuspectedIncident(camera, dto, detectedAt);

            AiDetection entity = new AiDetection();
            entity.setCamera(camera);
            entity.setIncident(linkedIncident);
            entity.setDetectionType(dto.getDetectionType());
            entity.setModelName(dto.getModelName());
            entity.setConfidenceScore(BigDecimal.valueOf(dto.getConfidence()).setScale(4, RoundingMode.HALF_UP));
            entity.setDetectionDetails(buildDetailsMap(dto));
            entity.setDetectedAt(detectedAt);

            aiDetectionRepository.save(entity);
            savedCount++;

            if (linkedIncident != null) {
                linkedCodes.add(linkedIncident.getIncidentCode());
            }
        }

        summary.setSavedDetections(savedCount);
        summary.setAssociatedIncidentCodes(new ArrayList<>(linkedCodes));
        return summary;
    }

    private void validateResult(PythonDetectionResultDto dto) {
        if (dto == null || dto.getDetectionType() == null || dto.getDetectionType().isBlank()
                || dto.getModelName() == null || dto.getModelName().isBlank()) {
            throw new AiServiceException("AI service returned a detection missing required fields.");
        }
        if (dto.getConfidence() < 0.0 || dto.getConfidence() > 1.0) {
            throw new AiServiceException("AI service returned an out-of-range confidence score: " + dto.getConfidence());
        }
    }

    private Incident resolveOrCreateSuspectedIncident(
            Camera camera,
            PythonDetectionResultDto dto,
            Instant detectedAt
    ) {
        IncidentType mappedType = mapToIncidentType(dto.getDetectionType());
        if (mappedType == null || dto.getConfidence() < lowConfidence) {
            return null;
        }

        Instant windowStart = detectedAt.minusSeconds(duplicateWindowSeconds);
        Optional<Incident> existing = incidentRepository
                .findFirstByCameraIdAndIncidentTypeAndIncidentStatusInAndDetectedAtAfterOrderByDetectedAtDesc(
                        camera.getId(), mappedType, OPEN_INCIDENT_STATUSES, windowStart
                );

        if (existing.isPresent()) {
            return existing.get();
        }

        Incident incident = new Incident();
        incident.setIncidentCode(generateUniqueCode());
        incident.setCamera(camera);
        incident.setIncidentType(mappedType);
        incident.setDescription(dto.getObservation() + " [AI observation; awaiting human verification]");
        incident.setSeverity(suggestSeverity(dto.getConfidence()));
        incident.setLatitude(camera.getLatitude());
        incident.setLongitude(camera.getLongitude());
        // Critical rule: AI never marks an incident VERIFIED.
        incident.setIncidentStatus(IncidentStatus.PENDING_VERIFICATION);
        incident.setDetectedAt(detectedAt);

        Incident saved = incidentRepository.save(incident);

        ResponseHistory history = new ResponseHistory();
        history.setIncident(saved);
        history.setPreviousStatus(null);
        history.setNewStatus(IncidentStatus.PENDING_VERIFICATION.name());
        history.setRemarks("Suspected incident created from AI observation (" + dto.getModelName() + ").");
        responseHistoryRepository.save(history);

        alertService.createAlertForIncident(
                saved,
                "AI_VERIFICATION_REQUIRED",
                "AI observation (" + dto.getDetectionType() + ") at " + camera.getCameraCode()
                        + " created " + saved.getIncidentCode() + " for operator verification."
        );

        try {
            telephonyCallService.initiateAutoAiCall(saved);
        } catch (Exception ignored) {
            // Do not fail incident creation if auto-calling encounters an error
        }

        return saved;
    }

    @Transactional
    public Incident resolveOrCreateIncidentFromExternalDetection(
            Camera camera,
            String detectionType,
            String modelName,
            double confidence,
            String observation,
            Instant detectedAt
    ) {
        PythonDetectionResultDto dto = new PythonDetectionResultDto();
        dto.setDetectionType(detectionType);
        dto.setModelName(modelName);
        dto.setConfidence(confidence);
        dto.setObservation(observation != null && !observation.isBlank()
                ? observation
                : "AI observation (" + detectionType + ")");
        return resolveOrCreateSuspectedIncident(camera, dto, detectedAt);
    }

    private IncidentType mapToIncidentType(String detectionType) {
        return switch (detectionType.toUpperCase()) {
            case "FIRE" -> IncidentType.FIRE;
            case "SMOKE" -> IncidentType.SMOKE;
            case "FALL_INDICATOR" -> IncidentType.FALL;
            case "POSSIBLE_ACCIDENT_INDICATOR" -> IncidentType.ACCIDENT;
            case "KNIFE_LIKE_OBJECT" -> IncidentType.SUSPECTED_PHYSICAL_ALTERCATION;
            case "CROWD_DENSITY_ELEVATED" -> IncidentType.CROWD_DISTURBANCE;
            default -> null;
        };
    }

    private IncidentSeverity suggestSeverity(double confidence) {
        if (confidence >= criticalConfidence) return IncidentSeverity.CRITICAL;
        if (confidence >= highConfidence) return IncidentSeverity.HIGH;
        if (confidence >= mediumConfidence) return IncidentSeverity.MEDIUM;
        return IncidentSeverity.LOW;
    }

    private Map<String, Object> buildDetailsMap(PythonDetectionResultDto dto) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("detection_id", dto.getDetectionId());
        details.put("observation", dto.getObservation());
        details.put("severity_suggestion", dto.getSeveritySuggestion());
        details.put("is_experimental", dto.isExperimental());
        details.put("human_verification_required", true);
        details.put("incident_verified", false);
        details.put("processing_time_ms", dto.getProcessingTimeMs());
        if (dto.getBoundingBoxes() != null) {
            details.put("bounding_boxes", dto.getBoundingBoxes());
        }
        if (dto.getMetadata() != null) {
            details.put("metadata", dto.getMetadata());
        }
        return details;
    }

    private Instant parseTimestamp(String iso) {
        if (iso == null || iso.isBlank()) return Instant.now();
        try {
            return Instant.parse(iso);
        } catch (Exception ex) {
            return Instant.now();
        }
    }

    private String generateUniqueCode() {
        long count = incidentRepository.count();
        String code = codeGenerator.generate(count);
        while (incidentRepository.existsByIncidentCode(code)) {
            count++;
            code = codeGenerator.generate(count);
        }
        return code;
    }
}
