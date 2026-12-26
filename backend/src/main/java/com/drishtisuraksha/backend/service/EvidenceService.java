package com.drishtisuraksha.backend.service;

import com.drishtisuraksha.backend.dto.request.EvidenceCreateRequest;
import com.drishtisuraksha.backend.dto.response.EvidenceResponse;
import com.drishtisuraksha.backend.entity.Incident;
import com.drishtisuraksha.backend.entity.IncidentEvidence;
import com.drishtisuraksha.backend.entity.User;
import com.drishtisuraksha.backend.repository.IncidentEvidenceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class EvidenceService {

    private final IncidentEvidenceRepository evidenceRepository;
    private final IncidentService incidentService;
    private final UserService userService;

    public EvidenceService(
            IncidentEvidenceRepository evidenceRepository,
            IncidentService incidentService,
            UserService userService
    ) {
        this.evidenceRepository = evidenceRepository;
        this.incidentService = incidentService;
        this.userService = userService;
    }

    @Transactional
    public EvidenceResponse registerEvidence(Long incidentId, EvidenceCreateRequest request) {
        Incident incident = incidentService.findEntityById(incidentId);
        User uploader = userService.findEntityById(request.getUploadedByUserId());

        IncidentEvidence evidence = new IncidentEvidence();
        evidence.setIncident(incident);
        evidence.setUploadedBy(uploader);
        evidence.setFileName(request.getFileName().trim());
        evidence.setFilePath(request.getFilePath().trim());
        evidence.setFileType(request.getFileType().trim());
        evidence.setFileSize(request.getFileSize());
        evidence.setEvidenceDescription(request.getEvidenceDescription());

        return EvidenceResponse.from(evidenceRepository.save(evidence));
    }

    @Transactional(readOnly = true)
    public List<EvidenceResponse> getEvidenceByIncident(Long incidentId) {
        incidentService.findEntityById(incidentId);
        return evidenceRepository.findByIncidentIdOrderByUploadedAtDesc(incidentId).stream()
                .map(EvidenceResponse::from)
                .toList();
    }
}
