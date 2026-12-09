package com.connor.stockreportgenerator.messaging;

import java.math.BigDecimal;
import java.time.Instant;


import com.connor.stockreportgenerator.client.sec.EarningsPerShareExtractor;
import com.connor.stockreportgenerator.dto.ValueMetricReportJobMessage;
import com.connor.stockreportgenerator.repository.ValueMetricReportJobRepository;
import com.connor.stockreportgenerator.repository.ValueMetricReportRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.connor.stockreportgenerator.model.ValueMetricReport;
import com.connor.stockreportgenerator.model.ValueMetricReportJob;

@Component
public class ValueMetricJobConsumer {

    private static final Logger log = LoggerFactory.getLogger(ValueMetricJobConsumer.class);

    private final EarningsPerShareExtractor earningsExtractor;
    private final ValueMetricReportJobRepository jobs;
    private final ValueMetricReportRepository reports;

    public ValueMetricJobConsumer(EarningsPerShareExtractor earningsExtractor,
                                  ValueMetricReportJobRepository jobs,
                                  ValueMetricReportRepository reports) {
        this.earningsExtractor = earningsExtractor;
        this.jobs = jobs;
        this.reports = reports;
    }

    @JmsListener(destination = "${app.queue.value-metric-report}")
    @Transactional
    public void consume(ValueMetricReportJobMessage message) {
        // Idempotency: job_id is unique on the report, so redelivery must not create a second one
        if (reports.existsByJob_JobIdentifier(message.jobIdentifier())) {
            log.info("Report already exists for job {}, skipping", message.jobIdentifier());
            return;
        }

        ValueMetricReportJob job = jobs.findById(message.jobIdentifier())
                .orElseThrow(() -> new IllegalStateException(
                        "Unknown  " + ValueMetricReportJob.class.getSimpleName() + "with identifier "  + message.jobIdentifier()));

        BigDecimal epsTenYearAverage = earningsExtractor.tenYearAverage(job.getCik());

        ValueMetricReport result = ValueMetricReport.builder()
                .type(message.reportType())
                .job(job)
                .earningsPerShareTenYearAverage(epsTenYearAverage)
                .build();
        jobs.markCompleted(message.jobIdentifier(), Instant.now());
        reports.save(result);
    }
}