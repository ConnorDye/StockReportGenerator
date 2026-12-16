package com.connor.stockreportgenerator.messaging;


import com.connor.stockreportgenerator.client.sec.ValueMetricReportExtractor;
import com.connor.stockreportgenerator.dto.ValueMetricReportJobMessage;
import com.connor.stockreportgenerator.error.RetriesExhaustedException;
import com.connor.stockreportgenerator.error.ValidRetryJobException;
import com.connor.stockreportgenerator.model.ValueMetricReport;
import com.connor.stockreportgenerator.model.ValueMetricReportJob;
import com.connor.stockreportgenerator.service.ValueMetricReportJobService;
import com.connor.stockreportgenerator.service.ValueMetricReportService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;


@Component
public class ValueMetricJobConsumer {

    private static final Logger LOGGER = LoggerFactory.getLogger(ValueMetricJobConsumer.class);

    private final ValueMetricReportExtractor reportExtractor;
    private final ValueMetricReportService reportService;
    private final ValueMetricReportJobService jobs;
    private final int maxRedeliveries;
    private final ValueMetricJobPublisher publisher;


    public ValueMetricJobConsumer(ValueMetricReportExtractor reportExtractor,
                                  ValueMetricReportService reportService, ValueMetricReportJobService jobs,
                                  @Value("${app.jms.max-redeliveries}") int maxRedeliveries,
                                  ValueMetricJobPublisher publisher) {
        this.reportExtractor = reportExtractor;
        this.reportService = reportService;
        this.jobs = jobs;
        this.maxRedeliveries = maxRedeliveries;
        this.publisher = publisher;
    }

    @JmsListener(destination = "${app.queue.value-metric-report}")
    public void consume(ValueMetricReportJobMessage message,
                        @Header(name = "JMSXDeliveryCount", defaultValue = "1") int deliveryCount) {
        ValueMetricReportJob job = jobs.findById(message.jobIdentifier()).orElse(null);
        if (job == null) {
            LOGGER.info("No job found with id {}", message.jobIdentifier());
            return;
        }

        //transactional inbox case - handles duplicate messages
        boolean claimed = jobs.claim(job.getJobIdentifier());
        if (!claimed) {
            LOGGER.info("Job {} already claimed with status: {}", job.getJobIdentifier(),  job.getStatus());
            return;
        }

        // Note - there can be a claim and crash case here, so we need to implement job recovery a check for this
        // TODO - every x amount of time republish jobs that never committed message to inbox

        try {
            // Do not hold DB connection during EDGAR external calls
            ValueMetricReport report = reportExtractor.buildReport(job);
            // tx 2: save report + mark completed as one atomic transaction
            reportService.saveReportAndCompleteJob(job, report);
            LOGGER.info("Report successfully generated for job: {}", job.getJobIdentifier());
        } catch (Exception exception) {
            //transient failures such as db blip, sec outage
            boolean retryable = validRetryFailure(exception);
            if (!retryable) {
                handlePoisonJob(exception, job, message);
                return;
            }
            if(deliveryCount > maxRedeliveries) {
                failAndDeadLetter(exception, job);
            } else {
                retryJob(deliveryCount, exception, job);
            }
        }
    }

    private void handlePoisonJob(Exception exception, ValueMetricReportJob job,
                                 ValueMetricReportJobMessage message) {
        LOGGER.error("Job {} failed permanently", job.getJobIdentifier(), exception);
        jobs.markFailed(job.getJobIdentifier(), exception.getMessage());   // let it throw: don't ack unrecorded
        try {
            publisher.deadLetterMessage(message);                          // DB row already holds the truth
        } catch (Exception e) {
            LOGGER.error("Could not publish job {} to the DLQ", job.getJobIdentifier(), e);
        }
    }

    private void failAndDeadLetter(Exception exception, ValueMetricReportJob job) {
        LOGGER.error("Job {} failed after {} attempts", job.getJobIdentifier(), maxRedeliveries + 1, exception);
        try {
            jobs.markFailed(job.getJobIdentifier(), exception.getMessage());
        } catch (Exception e) {
            LOGGER.error("Could not mark job {} as failed", job.getJobIdentifier(), e);
        }
        throw new RetriesExhaustedException(
                "Maximum redeliveries (%d) reached".formatted(maxRedeliveries), exception);
    }

    private void retryJob(int deliveryCount, Exception exception, ValueMetricReportJob job) {
        LOGGER.warn("Job {} failed on attempt {}, will retry", job.getJobIdentifier(), deliveryCount, exception);
        try {
            jobs.releaseClaim(job.getJobIdentifier());
        } catch (Exception e) {
            LOGGER.error("Could not release claim on job {}", job.getJobIdentifier(), e);
        }
        throw new ValidRetryJobException(exception.getMessage(), exception);
    }

    private boolean validRetryFailure(Throwable exception) {
        for (Throwable t = exception; t != null; t = t.getCause()) {
            if (t instanceof ResourceAccessException
                    || t instanceof HttpServerErrorException
                    || t instanceof HttpClientErrorException.TooManyRequests) {
                return true;
            }
        }
        return false;
    }

}
