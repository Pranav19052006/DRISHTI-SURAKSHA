package com.drishtisuraksha.backend.dto.response;

public class DashboardSummaryResponse {
    private long totalIncidents;
    private long pendingVerification;
    private long verifiedIncidents;
    private long activeIncidents;
    private long resolvedIncidents;
    private long falseAlarms;
    private long onlineCameras;
    private long offlineCameras;
    private long availableResponseTeams;

    public long getTotalIncidents() { return totalIncidents; }
    public void setTotalIncidents(long totalIncidents) { this.totalIncidents = totalIncidents; }
    public long getPendingVerification() { return pendingVerification; }
    public void setPendingVerification(long pendingVerification) { this.pendingVerification = pendingVerification; }
    public long getVerifiedIncidents() { return verifiedIncidents; }
    public void setVerifiedIncidents(long verifiedIncidents) { this.verifiedIncidents = verifiedIncidents; }
    public long getActiveIncidents() { return activeIncidents; }
    public void setActiveIncidents(long activeIncidents) { this.activeIncidents = activeIncidents; }
    public long getResolvedIncidents() { return resolvedIncidents; }
    public void setResolvedIncidents(long resolvedIncidents) { this.resolvedIncidents = resolvedIncidents; }
    public long getFalseAlarms() { return falseAlarms; }
    public void setFalseAlarms(long falseAlarms) { this.falseAlarms = falseAlarms; }
    public long getOnlineCameras() { return onlineCameras; }
    public void setOnlineCameras(long onlineCameras) { this.onlineCameras = onlineCameras; }
    public long getOfflineCameras() { return offlineCameras; }
    public void setOfflineCameras(long offlineCameras) { this.offlineCameras = offlineCameras; }
    public long getAvailableResponseTeams() { return availableResponseTeams; }
    public void setAvailableResponseTeams(long availableResponseTeams) { this.availableResponseTeams = availableResponseTeams; }
}
