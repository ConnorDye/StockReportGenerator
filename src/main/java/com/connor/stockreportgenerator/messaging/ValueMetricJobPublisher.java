package com.connor.stockreportgenerator.messaging;

import com.connor.stockreportgenerator.dto.ValueMetricReportJobMessage;
import com.connor.stockreportgenerator.repository.OutboxMessageRepository;
import com.connor.stockreportgenerator.repository.ValueMetricReportJobRepository;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Component
public class ValueMetricJobPublisher {

    private final OutboxMessageRepository outbox;
    private final ValueMetricReportJobRepository jobs;
    private final JmsTemplate jms;

    public ValueMetricJobPublisher(OutboxMessageRepository outbox,
                                   ValueMetricReportJobRepository jobs,
                                   JmsTemplate jms) {
        this.outbox = outbox;
        this.jobs = jobs;
        this.jms = jms;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void sendOne(UUID outboxId, ValueMetricReportJobMessage message) {
        outbox.lockUnsentById(outboxId).ifPresent(m -> {
            jms.convertAndSend(m.getDestination(), message);
            Instant now = Instant.now();
            outbox.markSent(List.of(outboxId), now);
            jobs.markQueued(message.jobIdentifier(), now);
        });
    }
}