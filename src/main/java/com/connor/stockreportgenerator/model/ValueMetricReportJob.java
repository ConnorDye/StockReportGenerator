package com.connor.stockreportgenerator.model;

import jakarta.persistence.*;
import lombok.Getter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.*;

/**
 * One row per processing run of an uploaded report. Lifecycle only: status, timing, attempts, error.
 * A report can have many jobs (retries or re-runs) without touching its metadata.
 */
@Entity
@Table(name = "value_metric_report_jobs")
@Getter
public class ValueMetricReportJob {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID jobIdentifier;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ValueMetricReportJobStatus status = ValueMetricReportJobStatus.RECEIVED;

    /** Incremented each time a consumer claims the job. */
    @Column(nullable = false)
    private int attempts;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant queuedAt;
    private Instant startedAt;
    private Instant completedAt;

    @Column(length = 500)
    private String errorMessage;

    @Column(name = "cik", nullable = false, length = 10)
    private String cik;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ValueMetricReportType reportType;

    @Column(name = "user_id", nullable = false, updatable = false, length = 100)
    private String userIdentifier;

    protected ValueMetricReportJob() { }   // JPA



    public ValueMetricReportJob(ValueMetricReportType reportType, String userIdentifier, String cik) {
        this.reportType = reportType;
        this.userIdentifier = userIdentifier;
        this.cik = cik;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

}