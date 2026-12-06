package com.connor.stockreportgenerator.messaging.job;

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
import org.springframework.transaction.annotation.Propagation;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
public class OutboxRelayScheduledPublisher {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelayScheduledPublisher.class);

    private final OutboxMessageRepository outbox;
    private final ValueMetricReportJobRepository jobs;
    private final JmsTemplate jms;
    private final ObjectMapper mapper;

    public OutboxRelayScheduledPublisher(OutboxMessageRepository outbox, ValueMetricReportJobRepository jobs, JmsTemplate jms, ObjectMapper mapper) {
        this.outbox = outbox;
        this.jobs = jobs;
        this.jms = jms;
        this.mapper = mapper;
    }

    // constructor omitted

    @Scheduled(fixedDelay = 1000)
    @Transactional
    public void relay() {
        List<OutboxMessage> batch = outbox.lockNextBatch(50);
        if (batch.isEmpty()) return;

        List<UUID> sentIds = new ArrayList<>();
        List<UUID> jobIds = new ArrayList<>();

        for (OutboxMessage m : batch) {
            try {
                var message = mapper.readValue(m.getPayload(), ValueMetricReportJobMessage.class);
                jms.convertAndSend(m.getDestination(), message);   // your JSON converter
                sentIds.add(m.getId());
                jobIds.add(m.getAggregateId());
            } catch (JmsException e) {
                log.warn("Broker unavailable; {} rows will retry next tick", batch.size() - sentIds.size(), e);
                break;
            }
        }

        if (sentIds.isEmpty()) return;
        Instant now = Instant.now();
        outbox.markSent(sentIds, now);
        jobIds.forEach(id -> jobs.markQueued(id, now));   // conditional on RECEIVED, so it's a no-op if already claimed
    }


    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void cleanup() {
        outbox.deleteSentBefore(Instant.now().minus(Duration.ofDays(1)));
    }
}