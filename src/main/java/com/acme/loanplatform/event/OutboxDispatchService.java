package com.acme.loanplatform.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Service
public class OutboxDispatchService {

    private static final Logger log = LoggerFactory.getLogger(OutboxDispatchService.class);

    private final OutboxEventRepository outboxRepository;
    private final KafkaTemplate<String, LoanEvent> kafkaTemplate;
    private final String topicName;

    public OutboxDispatchService(
            OutboxEventRepository outboxRepository,
            KafkaTemplate<String, LoanEvent> kafkaTemplate,
            @Value("${app.kafka.loan-topic}") String topicName
    ) {
        this.outboxRepository = outboxRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.topicName = topicName;
    }

    @Transactional
    public int dispatchPendingEvents() {
        List<OutboxEvent> pendingEvents =
                outboxRepository.findTop50ByPublishedAtIsNullOrderByCreatedAtAsc();

        int published = 0;
        for (OutboxEvent outboxEvent : pendingEvents) {
            try {
                kafkaTemplate.send(
                        topicName,
                        outboxEvent.getLoanId().toString(),
                        outboxEvent.toLoanEvent()
                ).get(10, TimeUnit.SECONDS);

                outboxEvent.markPublished();
                published++;
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Kafka publishing was interrupted.", exception);
            } catch (ExecutionException | TimeoutException exception) {
                throw new IllegalStateException(
                        "Could not publish outbox event " + outboxEvent.getLoanId(), exception
                );
            }
        }

        if (published > 0) {
            log.info("Published {} outbox event(s).", published);
        }
        return published;
    }
}
