package com.drishtisuraksha.backend.dto.request;

import com.drishtisuraksha.backend.enums.DispatchStatus;
import jakarta.validation.constraints.NotNull;

public class DispatchStatusUpdateRequest {

    @NotNull(message = "Dispatch status is required")
    private DispatchStatus dispatchStatus;

    private Long updatedByUserId;
    private String remarks;

    public DispatchStatus getDispatchStatus() { return dispatchStatus; }
    public void setDispatchStatus(DispatchStatus dispatchStatus) { this.dispatchStatus = dispatchStatus; }
    public Long getUpdatedByUserId() { return updatedByUserId; }
    public void setUpdatedByUserId(Long updatedByUserId) { this.updatedByUserId = updatedByUserId; }
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
}
