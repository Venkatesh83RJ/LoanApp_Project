package com.acme.loanplatform.loan;

import com.acme.loanplatform.common.BusinessRuleException;
import com.acme.loanplatform.common.ResourceNotFoundException;
import com.acme.loanplatform.event.OutboxEvent;
import com.acme.loanplatform.event.OutboxEventRepository;
import com.acme.loanplatform.loan.dto.LoanRequest;
import com.acme.loanplatform.loan.dto.LoanResponse;
import com.acme.loanplatform.user.AppUser;
import com.acme.loanplatform.user.AppUserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
public class LoanService {

    private final LoanRepository loanRepository;
    private final AppUserRepository userRepository;
    private final OutboxEventRepository outboxRepository;
    private final LoanCacheService loanCacheService;

    public LoanService(
            LoanRepository loanRepository,
            AppUserRepository userRepository,
            OutboxEventRepository outboxRepository,
            LoanCacheService loanCacheService
    ) {
        this.loanRepository = loanRepository;
        this.userRepository = userRepository;
        this.outboxRepository = outboxRepository;
        this.loanCacheService = loanCacheService;
    }

    @Transactional
    public LoanResponse create(String customerEmail, LoanRequest request) {
        AppUser customer = userRepository.findByEmail(customerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Customer account was not found."));

        LoanApplication loan = new LoanApplication(
                customer,
                request.amount(),
                request.termMonths(),
                request.purpose().trim()
        );

        LoanApplication saved = loanRepository.save(loan);
        outboxRepository.save(OutboxEvent.loanCreated(saved));
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<LoanResponse> getMyLoans(String customerEmail) {
        return loanRepository.findAllByCustomer_EmailOrderByCreatedAtDesc(customerEmail)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public LoanResponse getMyLoan(UUID loanId, String customerEmail) {
        String cacheKey = customerCacheKey(loanId, customerEmail);

        var cached = loanCacheService.get(cacheKey);
        if (cached.isPresent()) {
            return cached.get();
        }

        LoanApplication loan = loanRepository.findByIdAndCustomer_Email(loanId, customerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Loan application was not found."));

        LoanResponse response = toResponse(loan);
        loanCacheService.put(cacheKey, response);
        return response;
    }

    @Transactional(readOnly = true)
    public List<LoanResponse> getAllLoans() {
        return loanRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public LoanResponse getLoanAsAdmin(UUID loanId) {
        String cacheKey = adminCacheKey(loanId);
        var cached = loanCacheService.get(cacheKey);
        if (cached.isPresent()) {
            return cached.get();
        }

        LoanApplication loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan application was not found."));

        LoanResponse response = toResponse(loan);
        loanCacheService.put(cacheKey, response);
        return response;
    }

    @Transactional
    public LoanResponse updateStatus(UUID loanId, LoanStatus nextStatus) {
        LoanApplication loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan application was not found."));

        LoanStatus previousStatus = loan.getStatus();
        try {
            loan.changeStatus(nextStatus);
        } catch (IllegalStateException exception) {
            throw new BusinessRuleException(exception.getMessage());
        }

        LoanApplication saved = loanRepository.save(loan);
        outboxRepository.save(OutboxEvent.statusChanged(saved, previousStatus));

        loanCacheService.evict(customerCacheKey(loanId, saved.getCustomer().getEmail()));
        loanCacheService.evict(adminCacheKey(loanId));

        return toResponse(saved);
    }

    private LoanResponse toResponse(LoanApplication loan) {
        return new LoanResponse(
                loan.getId(),
                loan.getAmount(),
                loan.getTermMonths(),
                loan.getPurpose(),
                loan.getStatus(),
                loan.getCreatedAt(),
                loan.getUpdatedAt()
        );
    }

    private String customerCacheKey(UUID loanId, String email) {
        return "cache:loan:" + loanId + ":customer:" + sha256(email);
    }

    private String adminCacheKey(UUID loanId) {
        return "cache:loan:" + loanId + ":admin";
    }

    private String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable.", exception);
        }
    }
}
