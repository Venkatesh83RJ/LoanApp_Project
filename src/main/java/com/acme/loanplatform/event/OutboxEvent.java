package com.acme.loanplatform.event;

import com.acme.loanplatform.loan.LoanApplication;
import com.acme.loanplatform.loan.LoanStatus;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "outbox_events")
public class OutboxEvent {

    @Id
    private UUID id;

    @Column(name = "loan_id", nullable = false)
    private UUID loanId;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(name = "event_type", nullable = false, length = 50)
    private String eventType;

    @Column(name = "previous_status", length = 32)
    private String previousStatus;

    @Column(name = "new_status", nullable = false, length = 32)
    private String newStatus;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    protected OutboxEvent() {
    }

    private OutboxEvent(
            UUID id,
            UUID loanId,
            UUID customerId,
            String eventType,
            String previousStatus,
            String newStatus,
            BigDecimal amount
    ) {
        this.id = id;
        this.loanId = loanId;
        this.customerId = customerId;
        this.eventType = eventType;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
        this.amount = amount;
        this.occurredAt = Instant.now();
        this.createdAt = this.occurredAt;
    }

    public static OutboxEvent loanCreated(LoanApplication loan) {
        return new OutboxEvent(
                UUID.randomUUID(),
                loan.getId(),
                loan.getCustomer().getId(),
                "LOAN_CREATED",
                null,
                loan.getStatus().name(),
                loan.getAmount()
        );
    }

    public static OutboxEvent statusChanged(LoanApplication loan, LoanStatus previousStatus) {
        return new OutboxEvent(
                UUID.randomUUID(),
                loan.getId(),
                loan.getCustomer().getId(),
                "LOAN_STATUS_CHANGED",
                previousStatus.name(),
                loan.getStatus().name(),
                loan.getAmount()
        );
    }

    public LoanEvent toLoanEvent() {
        return new LoanEvent(
                id,
                loanId,
                customerId,
                eventType,
                previousStatus,
                newStatus,
                amount,
                occurredAt
        );
    }

    public void markPublished() {
        this.publishedAt = Instant.now();
    }

    public UUID getLoanId() {
        return loanId;
    }
}
