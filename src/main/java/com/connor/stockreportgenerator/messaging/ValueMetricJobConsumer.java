package com.connor.stockreportgenerator.messaging;

import java.util.Optional;
import java.util.UUID;


import com.connor.stockreportgenerator.client.sec.ValueMetricReportExtractor;
import com.connor.stockreportgenerator.dto.ValueMetricReportJobMessage;
import com.connor.stockreportgenerator.model.ValueMetricReport;
import com.connor.stockreportgenerator.model.ValueMetricReportJob;
import com.connor.stockreportgenerator.service.ValueMetricReportJobService;
import com.connor.stockreportgenerator.service.ValueMetricReportService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;


@Component
public class ValueMetricJobConsumer {

    private static final Logger LOGGER = LoggerFactory.getLogger(ValueMetricJobConsumer.class);

    private final ValueMetricReportExtractor reportExtractor;
    private final ValueMetricReportService reportService;
    private final ValueMetricReportJobService jobs;

    public ValueMetricJobConsumer(ValueMetricReportExtractor reportExtractor,
                                  ValueMetricReportService reportService, ValueMetricReportJobService jobs) {
        this.reportExtractor = reportExtractor;
        this.reportService = reportService;
        this.jobs = jobs;
    }

    @JmsListener(destination = "${app.queue.value-metric-report}")
    public void consume(ValueMetricReportJobMessage message) {
        ValueMetricReportJob job = jobs.findById(message.jobIdentifier()).orElse(null);
        if(job == null) {
            LOGGER.info("No job found with id {}", message.jobIdentifier());
            return;
        }

        boolean claimed = jobs.claim(job.getJobIdentifier());
        if (!claimed) {
            LOGGER.info("Job {} already claimed/completed, skipping", job.getJobIdentifier());
            return;
        }

        // Note - there can be a claim and crash case here, so we need to implement a check for this
        // TODO - claim in redis or have a job that runs every so often to check for claim and crash case

        try {
            // Do not hold DB connection during EDGAR external calls
            ValueMetricReport report = reportExtractor.buildReport(job);

            // tx 2: save report + mark completed as one unit
            reportService.saveReportAndCompleteJob(job, report);
            LOGGER.info("Report successfully generated for job: {}", job.getJobIdentifier());
        } catch (Exception e) {
            jobs.markFailed(job.getJobIdentifier(), e.getMessage());
            LOGGER.error("Job {} failed", job.getJobIdentifier(), e);
        }
    }



}