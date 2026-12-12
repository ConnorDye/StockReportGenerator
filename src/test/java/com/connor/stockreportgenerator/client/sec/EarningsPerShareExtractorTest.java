package com.connor.stockreportgenerator.client.sec;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;


public class EarningsPerShareExtractorTest {
    private static final String TEN_K = "10-K";
    private static final String TEN_Q = "10-Q";

    private static final LocalDate END_2008 = LocalDate.of(2008, 12, 31);
    private static final LocalDate END_2009 = LocalDate.of(2009, 12, 31);
    private static final LocalDate BEGINNING_2008 = END_2008.minusDays(365);
    private static final LocalDate BEGINNING_2009 = END_2009.minusDays(365);


    /** Full-year 10-K fact with an explicit filing date as 10-K facts repeat*/
    private static CompanyConcept.Fact createFactForAnnualReport(LocalDate start, LocalDate end,
                                                                 BigDecimal val, LocalDate filed) {
        return new CompanyConcept.Fact(start, end, val, TEN_K, filed);
    }

    /** Any-form fact, so the form filter can be tested on its own. */
    private static CompanyConcept.Fact createFact(LocalDate start, LocalDate end,
                                                  BigDecimal val, String form, LocalDate filed) {
        return new CompanyConcept.Fact(start, end, val, form, filed);
    }

    /** 3-month 10-Q style period, for the period-length filter. */
    private static CompanyConcept.Fact createFactForQuarterlyReport(LocalDate start, BigDecimal val) {
        LocalDate end = start.plusMonths(3).plusDays(30);
        return new CompanyConcept.Fact(start, end, val, TEN_K, end);
    }

    @Test
    void excludesFormsThatAreNot10K() {
        EarningsPerShareExtractor extractor = new EarningsPerShareExtractor(null);
        CompanyConcept.Fact tenQ = createFactForQuarterlyReport(BEGINNING_2008, BigDecimal.ONE);
        CompanyConcept.Fact tenK = createFactForAnnualReport(BEGINNING_2008, END_2008, BigDecimal.TEN, END_2008);


        Map<LocalDate, CompanyConcept.Fact> result =
                extractor.latestAnnualFactPerPeriod(List.of(tenQ, tenK));
        assertEquals(1, result.size());
    }

    @Test
    void duplicateAnnualReportFactForSamePeriodKeepMostRecentlyFiled() {
        EarningsPerShareExtractor extractor = new EarningsPerShareExtractor(null);
        CompanyConcept.Fact original = createFactForAnnualReport(
                BEGINNING_2008, END_2008, new BigDecimal("2.18"), END_2008);

        CompanyConcept.Fact adjustedForStockSplit = createFactForAnnualReport(
                BEGINNING_2008, END_2008, new BigDecimal("2.10"), END_2009);

        Map<LocalDate, CompanyConcept.Fact> result = extractor.latestAnnualFactPerPeriod(List.of(original, adjustedForStockSplit));

        assertEquals(1, result.size());
        assertSame(adjustedForStockSplit, result.get(END_2008));
    }
}
