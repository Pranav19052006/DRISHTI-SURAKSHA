package com.drishtisuraksha.backend.dto.response;

import com.drishtisuraksha.backend.entity.IncidentEvidence;

import java.time.Instant;

public class EvidenceResponse {
    private Long id;
    private Long incidentId;
    private Long uploadedByUserId;
    private String fileName;
    private String filePath;
    private String fileType;
    private Long fileSize;
    private String evidenceDescription;
    private Instant uploadedAt;

    public static EvidenceResponse from(IncidentEvidence e) {
        EvidenceResponse dto = new EvidenceResponse();
        dto.id = e.getId();
        dto.incidentId = e.getIncident().getId();
        dto.uploadedByUserId = e.getUploadedBy().getId();
        dto.fileName = e.getFileName();
        dto.filePath = e.getFilePath();
        dto.fileType = e.getFileType();
        dto.fileSize = e.getFileSize();
        dto.evidenceDescription = e.getEvidenceDescription();
        dto.uploadedAt = e.getUploadedAt();
        return dto;
    }

    public Long getId() { return id; }
    public Long getIncidentId() { return incidentId; }
    public Long getUploadedByUserId() { return uploadedByUserId; }
    public String getFileName() { return fileName; }
    public String getFilePath() { return filePath; }
    public String getFileType() { return fileType; }
    public Long getFileSize() { return fileSize; }
    public String getEvidenceDescription() { return evidenceDescription; }
    public Instant getUploadedAt() { return uploadedAt; }
}
