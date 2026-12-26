package com.drishtisuraksha.backend.ai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class PythonDetectedObjectDto {
    @JsonProperty("class_name")
    private String className;
    private double confidence;
    @JsonProperty("bounding_box")
    private PythonBoundingBoxDto boundingBox;

    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }
    public double getConfidence() { return confidence; }
    public void setConfidence(double confidence) { this.confidence = confidence; }
    public PythonBoundingBoxDto getBoundingBox() { return boundingBox; }
    public void setBoundingBox(PythonBoundingBoxDto boundingBox) { this.boundingBox = boundingBox; }
}
