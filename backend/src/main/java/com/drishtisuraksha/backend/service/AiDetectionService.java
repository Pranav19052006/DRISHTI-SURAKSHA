package com.drishtisuraksha.backend.service;

import com.drishtisuraksha.backend.ai.service.AiDetectionProcessingService;
import com.drishtisuraksha.backend.dto.request.AiDetectionRequest;
import com.drishtisuraksha.backend.dto.response.AiDetectionResponse;
import com.drishtisuraksha.backend.entity.AiDetection;
import com.drishtisuraksha.backend.entity.Camera;
import com.drishtisuraksha.backend.entity.Incident;
import com.drishtisuraksha.backend.enums.CameraStatus;
import com.drishtisuraksha.backend.exception.BadRequestException;
import com.drishtisuraksha.backend.repository.AiDetectionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class AiDetectionService {

    private final AiDetectionRepository aiDetectionRepository;
    private final CameraService cameraService;
    private final IncidentService incidentService;
    private final AiDetectionProcessingService aiDetectionProcessingService;

    public AiDetectionService(
            AiDetectionRepository aiDetectionRepository,
            CameraService cameraService,
            IncidentService incidentService,
            AiDetectionProcessingService aiDetectionProcessingService
    ) {
        this.aiDetectionRepository = aiDetectionRepository;
        this.cameraService = cameraService;
        this.incidentService = incidentService;
        this.aiDetectionProcessingService = aiDetectionProcessingService;
    }

    @Transactional
    public AiDetectionResponse recordDetection(AiDetectionRequest request) {
        Camera camera = cameraService.findEntityById(request.getCameraId());
        if (camera.getCameraStatus() != CameraStatus.ONLINE) {
            throw new BadRequestException("Deactivated/offline camera cannot submit AI detections: " + camera.getCameraCode());
        }

        Instant detectedAt = request.getDetectedAt() != null ? request.getDetectedAt() : Instant.now();
        Incident incident = null;
        if (request.getIncidentId() != null) {
            incident = incidentService.findEntityById(request.getIncidentId());
        } else {
            String obs = request.getDetectionDetails() != null && request.getDetectionDetails().get("observation") != null
                    ? String.valueOf(request.getDetectionDetails().get("observation"))
                    : "AI observation (" + request.getDetectionType() + ")";
            double conf = request.getConfidenceScore() != null ? request.getConfidenceScore().doubleValue() : 0.0;
            incident = aiDetectionProcessingService.resolveOrCreateIncidentFromExternalDetection(
                    camera,
                    request.getDetectionType().trim(),
                    request.getModelName().trim(),
                    conf,
                    obs,
                    detectedAt
            );
        }

        // Raw AI detections are stored independently and never auto-verify an incident.
        AiDetection detection = new AiDetection();
        detection.setCamera(camera);
        detection.setIncident(incident);
        detection.setDetectionType(request.getDetectionType().trim());
        detection.setModelName(request.getModelName().trim());
        detection.setConfidenceScore(request.getConfidenceScore());
        detection.setDetectionDetails(request.getDetectionDetails());
        detection.setEvidencePath(request.getEvidencePath());
        detection.setDetectedAt(detectedAt);

        return AiDetectionResponse.from(aiDetectionRepository.save(detection));
    }

    @Transactional(readOnly = true)
    public Page<AiDetectionResponse> getAllDetections(Pageable pageable) {
        return aiDetectionRepository.findAll(pageable).map(AiDetectionResponse::from);
    }

    @Transactional(readOnly = true)
    public Page<AiDetectionResponse> getDetectionsByCamera(Long cameraId, Pageable pageable) {
        cameraService.findEntityById(cameraId);
        return aiDetectionRepository.findByCameraId(cameraId, pageable).map(AiDetectionResponse::from);
    }

    @Transactional(readOnly = true)
    public Page<AiDetectionResponse> getDetectionsByIncident(Long incidentId, Pageable pageable) {
        incidentService.findEntityById(incidentId);
        return aiDetectionRepository.findByIncidentId(incidentId, pageable).map(AiDetectionResponse::from);
    }
}
