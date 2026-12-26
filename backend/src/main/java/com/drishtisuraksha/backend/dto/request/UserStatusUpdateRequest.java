package com.drishtisuraksha.backend.dto.request;

import com.drishtisuraksha.backend.enums.AccountStatus;
import jakarta.validation.constraints.NotNull;

public class UserStatusUpdateRequest {

    @NotNull(message = "Account status is required")
    private AccountStatus accountStatus;

    public AccountStatus getAccountStatus() { return accountStatus; }
    public void setAccountStatus(AccountStatus accountStatus) { this.accountStatus = accountStatus; }
}
