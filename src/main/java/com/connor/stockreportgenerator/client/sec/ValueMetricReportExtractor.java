package com.connor.stockreportgenerator.client.sec;

import com.connor.stockreportgenerator.model.ValueMetricReport;
import com.connor.stockreportgenerator.model.ValueMetricReportJob;
import com.connor.stockreportgenerator.service.ValueMetricReportService;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class ValueMetricReportExtractor {
    EarningsPerShareExtractor earningsExtractor;

    public ValueMetricReportExtractor(EarningsPerShareExtractor earningsExtractor) {
        this.earningsExtractor = earningsExtractor;
    }

    public ValueMetricReport buildReport(ValueMetricReportJob job){
        BigDecimal epsTenYearAverage = earningsExtractor.tenYearAverage(job.getCik());
        return ValueMetricReport.builder()
                .type(job.getReportType())
                .job(job)
                .earningsPerShareTenYearAverage(epsTenYearAverage)
                .build();
    }
}
