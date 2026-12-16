package com.acme.loanplatform.loan.dto;

import com.acme.loanplatform.loan.LoanStatus;
import jakarta.validation.constraints.NotNull;

public record LoanStatusUpdateRequest(
        @NotNull LoanStatus status
) {
}
