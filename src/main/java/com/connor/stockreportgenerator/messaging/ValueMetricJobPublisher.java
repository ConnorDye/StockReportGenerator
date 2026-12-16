package com.connor.stockreportgenerator.messaging;

import com.connor.stockreportgenerator.dto.ValueMetricReportJobMessage;
import com.connor.stockreportgenerator.repository.OutboxMessageRepository;
import com.connor.stockreportgenerator.repository.ValueMetricReportJobRepository;
import org.springframework.beans.factory.annotation.Value;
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
    private final String deadLetterDestination;

    public ValueMetricJobPublisher(OutboxMessageRepository outbox,
                                   ValueMetricReportJobRepository jobs,
                                   JmsTemplate jms,
                                   @Value("${app.queue.dead-letter-queue}") String deadLetterQueue) {
        this.outbox = outbox;
        this.jobs = jobs;
        this.jms = jms;
        this.deadLetterDestination = deadLetterQueue;
    }

    /**
     * 1. Publisher reads unsent outbox row (or gets the after-commit event)
     * 2. jms.convertAndSend(...)          → broker accepts the message
     * 3. outbox.markSent(id)              → app crashes / DB blip / timeout here
     * 4. Row is still "unsent"
     * 5. Poller picks it up again → sends it a second time
     * @param outboxId
     * @param message
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void sendOne(UUID outboxId, ValueMetricReportJobMessage message) {
        outbox.lockUnsentById(outboxId).ifPresent(m -> {
            jms.convertAndSend(m.getDestination(), message);
            Instant now = Instant.now();
            outbox.markSent(List.of(outboxId), now);
            jobs.markQueued(message.jobIdentifier(), now);
        });
    }



    public void deadLetterMessage(ValueMetricReportJobMessage message) {
        jms.convertAndSend(deadLetterDestination, message);
    }
}