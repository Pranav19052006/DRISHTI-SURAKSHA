package com.drishtisuraksha.backend.ai.dto;

import java.time.Instant;
import java.util.List;

public class AiServiceStatusDto {
    private String javaBackendStatus;
    private String aiServiceStatus;
    private String pythonVersion;
    private Integer modelsLoaded;
    private List<String> availableModules;
    private Instant checkedAt;

    public String getJavaBackendStatus() { return javaBackendStatus; }
    public void setJavaBackendStatus(String javaBackendStatus) { this.javaBackendStatus = javaBackendStatus; }
    public String getAiServiceStatus() { return aiServiceStatus; }
    public void setAiServiceStatus(String aiServiceStatus) { this.aiServiceStatus = aiServiceStatus; }
    public String getPythonVersion() { return pythonVersion; }
    public void setPythonVersion(String pythonVersion) { this.pythonVersion = pythonVersion; }
    public Integer getModelsLoaded() { return modelsLoaded; }
    public void setModelsLoaded(Integer modelsLoaded) { this.modelsLoaded = modelsLoaded; }
    public List<String> getAvailableModules() { return availableModules; }
    public void setAvailableModules(List<String> availableModules) { this.availableModules = availableModules; }
    public Instant getCheckedAt() { return checkedAt; }
    public void setCheckedAt(Instant checkedAt) { this.checkedAt = checkedAt; }
}
