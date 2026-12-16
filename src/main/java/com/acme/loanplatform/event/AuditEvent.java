package com.acme.loanplatform.event;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "audit_events")
public class AuditEvent {

    @Id
    @Column(name = "event_id")
    private UUID eventId;

    @Column(name = "loan_id", nullable = false)
    private UUID loanId;

    @Column(name = "event_type", nullable = false, length = 50)
    private String eventType;

    @Column(nullable = false, columnDefinition = "text")
    private String payload;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected AuditEvent() {
    }

    private AuditEvent(UUID eventId, UUID loanId, String eventType, String payload, Instant occurredAt) {
        this.eventId = eventId;
        this.loanId = loanId;
        this.eventType = eventType;
        this.payload = payload;
        this.occurredAt = occurredAt;
    }

    public UUID getEventId() {
        return eventId;
    }

    public UUID getLoanId() {
        return loanId;
    }

    public String getEventType() {
        return eventType;
    }

    public String getPayload() {
        return payload;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public static AuditEvent from(LoanEvent event) {
        return new AuditEvent(
                event.eventId(),
                event.loanId(),
                event.eventType(),
                event.toString(),
                event.occurredAt()
        );
    }
}
