package com.connor.stockreportgenerator.service;

import com.connor.stockreportgenerator.messaging.ValueMetricJobPublisher;
import com.connor.stockreportgenerator.model.ValueMetricJobCreatedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class ValueMetricJobAfterCommitListener {
    private static final Logger log = LoggerFactory.getLogger(ValueMetricJobAfterCommitListener.class);
    private final ValueMetricJobPublisher sender;


    public ValueMetricJobAfterCommitListener(ValueMetricJobPublisher valueMetricJobPublisher) {
        this.sender = valueMetricJobPublisher;

    }

    /** Runs only after the PDF row is committed, so a consumer can never see a missing id. */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onJobCommit(ValueMetricJobCreatedEvent event) {

        try {
            sender.sendOne(event.outbox().getId(), event.message());
        } catch (Exception e) {
            log.warn("Eager publish failed for job {}; relay will retry", event.message().jobIdentifier(), e);
        }
    }

}