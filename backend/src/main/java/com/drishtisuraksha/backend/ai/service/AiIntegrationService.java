package com.drishtisuraksha.backend.ai.service;

import com.drishtisuraksha.backend.ai.client.PythonAiClient;
import com.drishtisuraksha.backend.ai.dto.AiAnalysisSummaryDto;
import com.drishtisuraksha.backend.ai.dto.PythonDetectionResultDto;
import com.drishtisuraksha.backend.ai.dto.PythonVideoAnalysisDto;
import com.drishtisuraksha.backend.exception.BadRequestException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Validates uploaded media, forwards requests to PythonAiClient, and delegates
 * persistence to AiDetectionProcessingService.
 */
@Service
public class AiIntegrationService {

    private static final Set<String> ALLOWED_IMAGE_EXT = Set.of(".jpg", ".jpeg", ".png", ".bmp", ".webp");
    private static final Set<String> ALLOWED_VIDEO_EXT = Set.of(".mp4", ".avi", ".mov", ".mkv");
    private static final long MAX_IMAGE_BYTES = 10L * 1024 * 1024;
    private static final long MAX_VIDEO_BYTES = 50L * 1024 * 1024;

    private final PythonAiClient pythonAiClient;
    private final AiDetectionProcessingService processingService;

    public AiIntegrationService(
            PythonAiClient pythonAiClient,
            AiDetectionProcessingService processingService
    ) {
        this.pythonAiClient = pythonAiClient;
        this.processingService = processingService;
    }

    public Map<String, Object> getServiceInfo() {
        return pythonAiClient.getServiceInfo();
    }

    public Map<String, Object> getModelsStatus() {
        return pythonAiClient.getModelsStatus();
    }

    public Object getAvailableModules() {
        Map<String, Object> info = pythonAiClient.getServiceInfo();
        return info.getOrDefault("available_modules", Map.of());
    }

    public AiAnalysisSummaryDto analyzeImage(MultipartFile file, Long cameraId) {
        String safeFilename = validateUpload(file, ALLOWED_IMAGE_EXT, MAX_IMAGE_BYTES, "image/");
        byte[] bytes = readBytesSafely(file);
        List<PythonDetectionResultDto> results = pythonAiClient.analyzeImage(bytes, safeFilename, cameraId);
        return processingService.processDetections(cameraId, results);
    }

    public AiAnalysisSummaryDto analyzeVideo(MultipartFile file, Long cameraId, Double sampleFps) {
        String safeFilename = validateUpload(file, ALLOWED_VIDEO_EXT, MAX_VIDEO_BYTES, "video/");
        byte[] bytes = readBytesSafely(file);
        PythonVideoAnalysisDto videoResult = pythonAiClient.analyzeVideo(bytes, safeFilename, cameraId, sampleFps);
        List<PythonDetectionResultDto> observations = videoResult.getObservations() != null
                ? videoResult.getObservations()
                : List.of();
        return processingService.processDetections(cameraId, observations);
    }

    private String validateUpload(
            MultipartFile file,
            Set<String> allowedExt,
            long maxBytes,
            String expectedMimePrefix
    ) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Uploaded file must not be empty.");
        }
        if (file.getSize() > maxBytes) {
            throw new BadRequestException("Uploaded file exceeds maximum allowed size.");
        }

        String originalName = file.getOriginalFilename();
        if (originalName == null || originalName.isBlank()) {
            throw new BadRequestException("Filename is required.");
        }
        // Prevent path traversal
        String cleanName = originalName.replace("\\", "/");
        cleanName = cleanName.substring(cleanName.lastIndexOf('/') + 1);
        int dotIdx = cleanName.lastIndexOf('.');
        String ext = dotIdx >= 0 ? cleanName.substring(dotIdx).toLowerCase() : "";
        if (!allowedExt.contains(ext)) {
            throw new BadRequestException("Unsupported file extension: " + ext);
        }

        String contentType = file.getContentType();
        if (contentType != null && !contentType.startsWith(expectedMimePrefix)
                && !contentType.equals("application/octet-stream")) {
            throw new BadRequestException("Invalid MIME type: " + contentType);
        }

        return cleanName;
    }

    private byte[] readBytesSafely(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException ex) {
            throw new BadRequestException("Failed to read uploaded file.");
        }
    }
}
