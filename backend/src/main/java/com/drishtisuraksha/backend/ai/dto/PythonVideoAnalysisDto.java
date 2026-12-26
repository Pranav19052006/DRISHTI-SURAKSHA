package com.drishtisuraksha.backend.ai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public class PythonVideoAnalysisDto {
    @JsonProperty("analysis_id")
    private String analysisId;
    @JsonProperty("camera_id")
    private Long cameraId;
    @JsonProperty("sampled_frames")
    private int sampledFrames;
    @JsonProperty("total_frames")
    private int totalFrames;
    private double fps;
    @JsonProperty("processing_time_ms")
    private int processingTimeMs;
    private List<PythonDetectionResultDto> observations;

    public String getAnalysisId() { return analysisId; }
    public void setAnalysisId(String analysisId) { this.analysisId = analysisId; }
    public Long getCameraId() { return cameraId; }
    public void setCameraId(Long cameraId) { this.cameraId = cameraId; }
    public int getSampledFrames() { return sampledFrames; }
    public void setSampledFrames(int sampledFrames) { this.sampledFrames = sampledFrames; }
    public int getTotalFrames() { return totalFrames; }
    public void setTotalFrames(int totalFrames) { this.totalFrames = totalFrames; }
    public double getFps() { return fps; }
    public void setFps(double fps) { this.fps = fps; }
    public int getProcessingTimeMs() { return processingTimeMs; }
    public void setProcessingTimeMs(int processingTimeMs) { this.processingTimeMs = processingTimeMs; }
    public List<PythonDetectionResultDto> getObservations() { return observations; }
    public void setObservations(List<PythonDetectionResultDto> observations) { this.observations = observations; }
}
