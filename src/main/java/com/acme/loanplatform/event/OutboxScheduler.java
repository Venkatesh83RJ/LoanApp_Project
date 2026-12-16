package com.acme.loanplatform.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OutboxScheduler {

    private static final Logger log = LoggerFactory.getLogger(OutboxScheduler.class);

    private final OutboxDispatchService dispatchService;

    public OutboxScheduler(OutboxDispatchService dispatchService) {
        this.dispatchService = dispatchService;
    }

    @Scheduled(fixedDelayString = "${app.outbox.poll-interval-ms:2000}")
    public void publishPendingEvents() {
        try {
            dispatchService.dispatchPendingEvents();
        } catch (Exception exception) {
            log.error("Outbox dispatch failed; unpublished events will be retried.", exception);
        }
    }
}
