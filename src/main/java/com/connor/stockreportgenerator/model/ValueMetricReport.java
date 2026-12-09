package com.connor.stockreportgenerator.model;

import jakarta.persistence.*;
import lombok.Builder;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Builder
public class ValueMetricReport {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    private ValueMetricReportType type;

    @Column
    private BigDecimal earningsPerShareTenYearAverage;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "job_id",
            referencedColumnName = "jobIdentifier",   // the @Id field name on ValueMetricReportJob
            insertable = false,
            updatable = false,
            foreignKey = @ForeignKey(name = "fk_report_job"))
    private ValueMetricReportJob job;


}
