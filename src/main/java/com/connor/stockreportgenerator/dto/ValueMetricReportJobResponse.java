package com.connor.stockreportgenerator.dto;

import com.connor.stockreportgenerator.model.AnnualReportMetadata;
import com.connor.stockreportgenerator.model.ValueMetricReportJob;
import com.connor.stockreportgenerator.model.ValueMetricReportJobStatus;
import com.connor.stockreportgenerator.model.ValueMetricReportType;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ValueMetricReportJobResponse(
        UUID jobId,
        ValueMetricReportJobStatus status,
        Instant createdAt,
        Instant completedAt) {


    public static ValueMetricReportJobResponse from(
            UUID jobId,
            ValueMetricReportJobStatus status,
            Instant createdAt,
            Instant completedAt) {

        return new ValueMetricReportJobResponse(
                jobId,
                status,
                createdAt,
                completedAt
        );
    }

    public static ValueMetricReportJobResponse from(ValueMetricReportJob job) {
        return new ValueMetricReportJobResponse(
                job.getJobIdentifier(),
                job.getStatus(),
                job.getCreatedAt(),
                job.getCompletedAt()
        );
    }

}
