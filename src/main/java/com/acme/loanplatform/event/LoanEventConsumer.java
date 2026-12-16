package com.acme.loanplatform.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class LoanEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(LoanEventConsumer.class);

    private final AuditEventRepository auditEventRepository;

    public LoanEventConsumer(AuditEventRepository auditEventRepository) {
        this.auditEventRepository = auditEventRepository;
    }

    @KafkaListener(
            topics = "${app.kafka.loan-topic}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    @Transactional
    public void consume(LoanEvent event) {
        // eventId is the primary key, so replayed Kafka messages are idempotent.
        if (auditEventRepository.existsById(event.eventId())) {
            log.debug("Ignoring duplicate loan event {}.", event.eventId());
            return;
        }

        auditEventRepository.save(AuditEvent.from(event));
        log.info("Recorded {} event for loan {}.", event.eventType(), event.loanId());
    }
}
