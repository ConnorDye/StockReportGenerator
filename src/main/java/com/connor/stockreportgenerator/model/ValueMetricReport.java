package com.connor.stockreportgenerator.model;

import jakarta.persistence.*;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
public class ValueMetricReport {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    private ValueMetricReportType type;

    @Column
    private String priceToEarnings10YearAverage;



    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "job_id", nullable = false, unique = true, updatable = false)
    private ValueMetricReportJob job;


    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "value_metric_report_source",
            joinColumns = @JoinColumn(name = "value_metric_report_id"),
            inverseJoinColumns = @JoinColumn(name = "annual_report_metadata_id")
    )
    private Set<AnnualReportMetadata> sourceAnnualReports = new HashSet<>();
}
