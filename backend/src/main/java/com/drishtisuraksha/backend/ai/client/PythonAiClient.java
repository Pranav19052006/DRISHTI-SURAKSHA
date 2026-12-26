package com.drishtisuraksha.backend.ai.client;

import com.drishtisuraksha.backend.ai.dto.PythonDetectionResultDto;
import com.drishtisuraksha.backend.ai.dto.PythonVideoAnalysisDto;
import com.drishtisuraksha.backend.ai.exception.AiServiceException;
import com.drishtisuraksha.backend.ai.exception.AiServiceUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;
import java.util.Map;

/**
 * HTTP client communicating with the Python FastAPI AI Detection Service.
 * Never logs API keys or raw media bytes.
 */
@Component
public class PythonAiClient {

    private final RestClient restClient;
    private final String apiKey;

    public PythonAiClient(
            RestClient pythonAiRestClient,
            @Value("${drishti.ai.api-key:}") String apiKey
    ) {
        this.restClient = pythonAiRestClient;
        this.apiKey = apiKey;
    }

    public Map<String, Object> getHealth() {
        return getMap("/health");
    }

    public Map<String, Object> getServiceInfo() {
        return getMap("/api/v1/ai/info");
    }

    public Map<String, Object> getModelsStatus() {
        return getMap("/api/v1/ai/models/status");
    }

    public Map<String, Object> getMobileCameraStatus() {
        return getMap("/api/v1/ai/camera/status");
    }

    public Map<String, Object> postMobileCameraAction(String path, Map<String, Object> body) {
        try {
            RestClient.RequestBodySpec spec = restClient.post()
                    .uri(path)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body != null ? body : Map.of());
            applyApiKey(spec);
            Map<String, Object> result = spec.retrieve().body(new ParameterizedTypeReference<>() {});
            return result != null ? result : Map.of();
        } catch (ResourceAccessException ex) {
            throw new AiServiceUnavailableException("Python AI service is unavailable at " + path, ex);
        } catch (RestClientResponseException ex) {
            throw new AiServiceException("Mobile camera action failed (HTTP " + ex.getStatusCode().value() + ")", ex);
        }
    }

    public List<PythonDetectionResultDto> analyzeImage(byte[] fileBytes, String filename, Long cameraId) {
        MultiValueMap<String, Object> body = buildMultipartBody(fileBytes, filename, cameraId);
        try {
            RestClient.RequestBodySpec spec = restClient.post()
                    .uri("/api/v1/ai/detect/image")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(body);
            applyApiKey(spec);

            ImageDetectionWrapper response = spec.retrieve().body(ImageDetectionWrapper.class);
            if (response == null || response.getResults() == null) {
                throw new AiServiceException("Python AI service returned an empty image detection response.");
            }
            return response.getResults();
        } catch (ResourceAccessException ex) {
            throw new AiServiceUnavailableException("Python AI service is unavailable or timed out.", ex);
        } catch (RestClientResponseException ex) {
            throw new AiServiceException("Python AI service rejected image analysis (HTTP " + ex.getStatusCode().value() + ").", ex);
        }
    }

    public PythonVideoAnalysisDto analyzeVideo(byte[] fileBytes, String filename, Long cameraId, Double sampleFps) {
        MultiValueMap<String, Object> body = buildMultipartBody(fileBytes, filename, cameraId);
        if (sampleFps != null && sampleFps > 0) {
            body.add("sample_fps", String.valueOf(sampleFps));
        }
        try {
            RestClient.RequestBodySpec spec = restClient.post()
                    .uri("/api/v1/ai/detect/video")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(body);
            applyApiKey(spec);

            PythonVideoAnalysisDto response = spec.retrieve().body(PythonVideoAnalysisDto.class);
            if (response == null) {
                throw new AiServiceException("Python AI service returned an empty video analysis response.");
            }
            return response;
        } catch (ResourceAccessException ex) {
            throw new AiServiceUnavailableException("Python AI service is unavailable or timed out.", ex);
        } catch (RestClientResponseException ex) {
            throw new AiServiceException("Python AI service rejected video analysis (HTTP " + ex.getStatusCode().value() + ").", ex);
        }
    }

    private Map<String, Object> getMap(String uri) {
        try {
            RestClient.RequestHeadersSpec<?> spec = restClient.get().uri(uri);
            if (apiKey != null && !apiKey.isBlank()) {
                spec.header("X-AI-Service-Key", apiKey);
            }
            Map<String, Object> result = spec.retrieve().body(new ParameterizedTypeReference<>() {});
            if (result == null) {
                throw new AiServiceException("Empty response from Python AI service at " + uri);
            }
            return result;
        } catch (ResourceAccessException ex) {
            throw new AiServiceUnavailableException("Python AI service is unavailable at " + uri, ex);
        } catch (RestClientResponseException ex) {
            throw new AiServiceException("Python AI service error at " + uri + " (HTTP " + ex.getStatusCode().value() + ")", ex);
        }
    }

    private void applyApiKey(RestClient.RequestBodySpec spec) {
        if (apiKey != null && !apiKey.isBlank()) {
            spec.header("X-AI-Service-Key", apiKey);
        }
    }

    private MultiValueMap<String, Object> buildMultipartBody(byte[] fileBytes, String filename, Long cameraId) {
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        ByteArrayResource resource = new ByteArrayResource(fileBytes) {
            @Override
            public String getFilename() {
                return filename;
            }
        };
        body.add("file", resource);
        if (cameraId != null) {
            body.add("camera_id", String.valueOf(cameraId));
        }
        return body;
    }

    public static class ImageDetectionWrapper {
        private List<PythonDetectionResultDto> results;

        public List<PythonDetectionResultDto> getResults() { return results; }
        public void setResults(List<PythonDetectionResultDto> results) { this.results = results; }
    }
}
