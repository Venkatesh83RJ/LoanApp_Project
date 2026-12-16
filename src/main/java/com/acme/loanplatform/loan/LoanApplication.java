package com.acme.loanplatform.loan;

import com.acme.loanplatform.user.AppUser;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "loan_applications")
public class LoanApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private AppUser customer;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(name = "term_months", nullable = false)
    private int termMonths;

    @Column(nullable = false, length = 500)
    private String purpose;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private LoanStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(nullable = false)
    private long version;

    protected LoanApplication() {
    }

    public LoanApplication(AppUser customer, BigDecimal amount, int termMonths, String purpose) {
        this.customer = customer;
        this.amount = amount;
        this.termMonths = termMonths;
        this.purpose = purpose;
        this.status = LoanStatus.PENDING;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    @PrePersist
    void prePersist() {
        Instant now = Instant.now();
        if (createdAt == null) {
            createdAt = now;
        }
        if (updatedAt == null) {
            updatedAt = now;
        }
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = Instant.now();
    }

    public void changeStatus(LoanStatus nextStatus) {
        if (nextStatus == null || nextStatus == status) {
            throw new IllegalStateException("Choose a different loan status.");
        }

        boolean allowed = switch (status) {
            case PENDING -> nextStatus == LoanStatus.UNDER_REVIEW || nextStatus == LoanStatus.REJECTED;
            case UNDER_REVIEW -> nextStatus == LoanStatus.APPROVED || nextStatus == LoanStatus.REJECTED;
            case APPROVED, REJECTED -> false;
        };

        if (!allowed) {
            throw new IllegalStateException(
                    "Invalid status transition from " + status + " to " + nextStatus + "."
            );
        }

        this.status = nextStatus;
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public AppUser getCustomer() {
        return customer;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public int getTermMonths() {
        return termMonths;
    }

    public String getPurpose() {
        return purpose;
    }

    public LoanStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
