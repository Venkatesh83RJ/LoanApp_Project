package com.acme.loanplatform.loan;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LoanRepository extends JpaRepository<LoanApplication, UUID> {

    List<LoanApplication> findAllByCustomer_EmailOrderByCreatedAtDesc(String email);

    Optional<LoanApplication> findByIdAndCustomer_Email(UUID id, String email);

    List<LoanApplication> findAllByOrderByCreatedAtDesc();
}
