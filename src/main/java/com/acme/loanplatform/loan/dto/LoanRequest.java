package com.acme.loanplatform.loan.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record LoanRequest(
        @NotNull
        @DecimalMin(value = "1000.00", message = "Minimum loan amount is 1000.")
        @Digits(integer = 13, fraction = 2)
        BigDecimal amount,

        @Min(value = 6, message = "Minimum loan term is 6 months.")
        @Max(value = 360, message = "Maximum loan term is 360 months.")
        int termMonths,

        @NotBlank
        @Size(max = 500)
        String purpose
) {
}
