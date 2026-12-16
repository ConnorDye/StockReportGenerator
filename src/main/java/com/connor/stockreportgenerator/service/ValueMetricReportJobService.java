package com.connor.stockreportgenerator.service;

import com.connor.stockreportgenerator.dto.ValueMetricReportJobMessage;
import com.connor.stockreportgenerator.model.*;
import com.connor.stockreportgenerator.repository.OutboxMessageRepository;
import com.connor.stockreportgenerator.repository.ValueMetricReportJobRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Small status transitions on the job table. REQUIRES_NEW so they work from an after-commit
 * callback (where the original transaction is finished) and from the JMS listener thread.
 * All ids here are JOB ids, not report/metadata ids.
 */
@Service
public class ValueMetricReportJobService {

    private static final Set<ValueMetricReportJobStatus> CLAIMABLE = Set.of(
            ValueMetricReportJobStatus.RECEIVED,
            ValueMetricReportJobStatus.QUEUED,
            ValueMetricReportJobStatus.FAILED);

    private final ValueMetricReportJobRepository jobs;
    private final String queue;
    private final ObjectMapper mapper;
    private final OutboxMessageRepository outbox;
    private final ApplicationEventPublisher events;
    private final Duration claimLease;
    private final int maxRetries;


    public ValueMetricReportJobService(ValueMetricReportJobRepository jobs,
                                       @Value("${app.queue.value-metric-report}") String queue,
                                       @Value("${app.job.lease:PT5M}") Duration lease,
                                       @Value("#{${app.jms.max-redeliveries} + 1}") int maxRetries,
                                       ObjectMapper mapper, OutboxMessageRepository outbox, ApplicationEventPublisher events) {
        this.jobs = jobs;
        this.queue = queue;
        this.mapper = mapper;
        this.outbox = outbox;
        this.events = events;
        this.claimLease = lease;
        this.maxRetries = maxRetries;
    }

    @Transactional
    public void markQueued(UUID jobId) {
        jobs.markQueued(jobId, Instant.now());
    }

    /** @return true if this caller now owns the job; false if it is running within its lease, done, or exhausted. */
    @Transactional
    public boolean claim(UUID jobId) {
        Instant now = Instant.now();
        return jobs.claim(jobId, now, now.minus(claimLease), maxRetries, CLAIMABLE) == 1;
    }

    @Transactional
    public void markCompleted(UUID jobId) {
        jobs.markCompleted(jobId, Instant.now());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(UUID jobId, String error) {
        String message = (error == null || error.isBlank()) ? "unknown error" : error;
        jobs.markFailed(jobId, message.substring(0, Math.min(message.length(), 500)));
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public ValueMetricReportJob save(ValueMetricReportJob job) {
        ValueMetricReportJob saved = jobs.save(job);
        ValueMetricReportJobMessage reportMessage = new ValueMetricReportJobMessage(
                saved.getJobIdentifier(),
                saved.getCik(),
                saved.getReportType(),
                saved.getUserIdentifier(),
                saved.getCreatedAt());

        OutboxMessage outboxMessage = outbox.save(new OutboxMessage(
                saved.getJobIdentifier(), queue, mapper.writeValueAsString(reportMessage)));

        //@TransactionalEventListener (default AFTER_COMMIT): Spring holds the event until the transaction commits successfully, then delivers it.
        // If either save fails, or the commit fails, the event is dropped.
        events.publishEvent(new ValueMetricJobCreatedEvent(outboxMessage, reportMessage));
        return saved;
    }

    @Transactional(readOnly = true)
    public Optional<ValueMetricReportJob> findById(UUID jobId) {
        return jobs.findById(jobId);
    }

    @Transactional
    public int releaseClaim(UUID id){
        return jobs.releaseClaim(id);
    }


}
