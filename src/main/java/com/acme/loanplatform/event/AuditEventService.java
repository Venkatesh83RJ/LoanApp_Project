package com.acme.loanplatform.event;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class AuditEventService {

    private final AuditEventRepository auditEventRepository;

    public AuditEventService(AuditEventRepository auditEventRepository) {
        this.auditEventRepository = auditEventRepository;
    }

    @Transactional(readOnly = true)
    public List<AuditEventResponse> getEvents(UUID loanId) {
        return auditEventRepository.findTop100ByLoanIdOrderByOccurredAtDesc(loanId)
                .stream()
                .map(event -> new AuditEventResponse(
                        event.getEventId(),
                        event.getLoanId(),
                        event.getEventType(),
                        event.getPayload(),
                        event.getOccurredAt()
                ))
                .toList();
    }
}
