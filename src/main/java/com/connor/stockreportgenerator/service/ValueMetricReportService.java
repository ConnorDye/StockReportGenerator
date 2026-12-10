package com.connor.stockreportgenerator.service;

import com.connor.stockreportgenerator.model.ValueMetricReport;
import com.connor.stockreportgenerator.model.ValueMetricReportJob;
import com.connor.stockreportgenerator.repository.ValueMetricReportRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;



@Service
@RequiredArgsConstructor
public class ValueMetricReportService {
    private final ValueMetricReportJobService jobs;
    private final ValueMetricReportRepository reports;


    @Transactional
    public void saveReportAndCompleteJob(ValueMetricReportJob job, ValueMetricReport report) {
        reports.save(report);
        jobs.markCompleted(job.getJobIdentifier());
    }


}

