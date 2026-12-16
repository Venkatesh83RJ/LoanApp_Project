package com.acme.loanplatform.loan;

import com.acme.loanplatform.event.AuditEventResponse;
import com.acme.loanplatform.event.AuditEventService;
import com.acme.loanplatform.loan.dto.LoanResponse;
import com.acme.loanplatform.loan.dto.LoanStatusUpdateRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/loans")
@PreAuthorize("hasRole('ADMIN')")
public class AdminLoanController {

    private final LoanService loanService;
    private final AuditEventService auditEventService;

    public AdminLoanController(LoanService loanService, AuditEventService auditEventService) {
        this.loanService = loanService;
        this.auditEventService = auditEventService;
    }

    @GetMapping
    public List<LoanResponse> getAllLoans() {
        return loanService.getAllLoans();
    }

    @GetMapping("/{loanId}")
    public LoanResponse getLoan(@PathVariable UUID loanId) {
        return loanService.getLoanAsAdmin(loanId);
    }

    @GetMapping("/{loanId}/events")
    public List<AuditEventResponse> getLoanEvents(@PathVariable UUID loanId) {
        loanService.getLoanAsAdmin(loanId); // Verify the loan exists before returning its audit history.
        return auditEventService.getEvents(loanId);
    }

    @PatchMapping("/{loanId}/status")
    public LoanResponse updateStatus(
            @PathVariable UUID loanId,
            @Valid @RequestBody LoanStatusUpdateRequest request
    ) {
        return loanService.updateStatus(loanId, request.status());
    }
}
