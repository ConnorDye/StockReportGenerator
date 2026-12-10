package com.connor.stockreportgenerator.messaging;

import com.connor.stockreportgenerator.dto.ValueMetricReportJobMessage;
import com.connor.stockreportgenerator.model.OutboxMessage;
import com.connor.stockreportgenerator.repository.OutboxMessageRepository;
import com.connor.stockreportgenerator.repository.ValueMetricReportJobRepository;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jms.JmsException;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Transactional Outbox guarantees an at-least once delivery. Note that duplicate messages can be sent in the following case:
 * 1. Publisher reads unsent outbox row (or gets the after-commit event)
 * 2. jms.convertAndSend(...)          → broker accepts the message
 * 3. outbox.markSent(id)              → (DUPLICATE POTENTIAL HERE) app crashes / DB blip / timeout here
 * 4. Row is still "unsent"
 * 5. Poller picks it up again → sends it a second time
 */

@Component
public class OutboxRelayScheduledPublisher {

    private static final Logger LOGGER = LoggerFactory.getLogger(OutboxRelayScheduledPublisher.class);

    private final OutboxMessageRepository outbox;
    private final JmsTemplate jms;
    private final ObjectMapper mapper;

    public OutboxRelayScheduledPublisher(OutboxMessageRepository outbox, JmsTemplate jms, ObjectMapper mapper) {
        this.outbox = outbox;
        this.jms = jms;
        this.mapper = mapper;
    }


    @Scheduled(fixedDelay = 1000)
    @Transactional
    public void relay() {
        List<OutboxMessage> batch = outbox.lockNextBatch(50);
        if (batch.isEmpty()) {
            return;
        }



        for (OutboxMessage m : batch) {
            try {
                ValueMetricReportJobMessage message = mapper.readValue(m.getPayload(), ValueMetricReportJobMessage.class);
                jms.convertAndSend(m.getDestination(), message);
                Instant now = Instant.now();
                outbox.markSent(List.of(m.getId()), now);
            } catch (JmsException e) {
                LOGGER.error("Could not send {} with identifier: {}", OutboxMessage.class.getName(), m.getId());
                break;
            }
        }


    }


    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void cleanup() {
        outbox.deleteSentBefore(Instant.now().minus(Duration.ofDays(1)));
    }
}