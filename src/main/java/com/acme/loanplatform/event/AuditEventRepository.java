package com.acme.loanplatform.event;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AuditEventRepository extends JpaRepository<AuditEvent, UUID> {

    List<AuditEvent> findTop100ByLoanIdOrderByOccurredAtDesc(UUID loanId);
}
