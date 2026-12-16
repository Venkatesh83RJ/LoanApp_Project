package com.acme.loanplatform.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record LoanEvent(
        UUID eventId,
        UUID loanId,
        UUID customerId,
        String eventType,
        String previousStatus,
        String newStatus,
        BigDecimal amount,
        Instant occurredAt
) {
}
