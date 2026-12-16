package com.acme.loanplatform.event;

import java.time.Instant;
import java.util.UUID;

public record AuditEventResponse(
        UUID eventId,
        UUID loanId,
        String eventType,
        String payload,
        Instant occurredAt
) {
}
