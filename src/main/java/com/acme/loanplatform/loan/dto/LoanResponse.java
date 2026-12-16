package com.acme.loanplatform.loan.dto;

import com.acme.loanplatform.loan.LoanStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record LoanResponse(
        UUID id,
        BigDecimal amount,
        int termMonths,
        String purpose,
        LoanStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
