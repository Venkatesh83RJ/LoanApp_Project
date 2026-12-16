package com.acme.loanplatform.loan;

import com.acme.loanplatform.loan.dto.LoanRequest;
import com.acme.loanplatform.loan.dto.LoanResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/loans")
public class LoanController {

    private final LoanService loanService;

    public LoanController(LoanService loanService) {
        this.loanService = loanService;
    }

    @PostMapping
    public ResponseEntity<LoanResponse> create(
            Authentication authentication,
            @Valid @RequestBody LoanRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(loanService.create(authentication.getName(), request));
    }

    @GetMapping
    public List<LoanResponse> getMyLoans(Authentication authentication) {
        return loanService.getMyLoans(authentication.getName());
    }

    @GetMapping("/{loanId}")
    public LoanResponse getMyLoan(
            Authentication authentication,
            @PathVariable UUID loanId
    ) {
        return loanService.getMyLoan(loanId, authentication.getName());
    }
}
