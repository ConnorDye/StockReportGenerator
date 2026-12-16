package com.connor.stockreportgenerator.client.sec;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;


public class EarningsPerShareExtractorTest {
    private final static EarningsPerShareExtractor extractor = new EarningsPerShareExtractor(null);
    private final static String ANNUAL_REPORT_AMENDMENT_FORM_IDENTIFIER = "10-K/A";
    private final static String ANNUAL_REPORT_FORM_IDENTIFIER = "10-K";
    private static final String QUARTERLY_REPORT_FORM_IDENTIFIER = "10-Q";

    private static final LocalDate END_2008 = LocalDate.of(2008, 12, 31);
    private static final LocalDate END_2009 = LocalDate.of(2009, 12, 31);
    private static final LocalDate BEGINNING_2008 = END_2008.minusDays(365);
    private static final LocalDate BEGINNING_2009 = END_2009.minusDays(365);


    /** Full-year 10-K fact with an explicit filing date as 10-K facts repeat*/
    private static CompanyConcept.Fact createFactForAnnualReport(LocalDate start, LocalDate end,
                                                                 BigDecimal val, LocalDate filed) {
        return new CompanyConcept.Fact(start, end, val, ANNUAL_REPORT_FORM_IDENTIFIER, filed);
    }

    /** Any-form fact, so the form filter can be tested on its own. */
    private static CompanyConcept.Fact createFact(LocalDate start, LocalDate end,
                                                  BigDecimal val, String form, LocalDate filed) {
        return new CompanyConcept.Fact(start, end, val, form, filed);
    }

    /** 3-month 10-Q style period, for the period-length filter. */
    private static CompanyConcept.Fact createFactForQuarterlyReport(LocalDate start, BigDecimal val) {
        LocalDate end = start.plusMonths(3).plusDays(30);
        return new CompanyConcept.Fact(start, end, val, ANNUAL_REPORT_FORM_IDENTIFIER, end);
    }

    @Test
    void excludesFormsThatAreNot10K() {
        CompanyConcept.Fact tenQ = createFactForQuarterlyReport(BEGINNING_2008, BigDecimal.ONE);
        CompanyConcept.Fact tenK = createFactForAnnualReport(BEGINNING_2008, END_2008, BigDecimal.TEN, END_2008);


        Map<LocalDate, CompanyConcept.Fact> result =
                extractor.latestAnnualFactPerPeriod(List.of(tenQ, tenK));
        assertEquals(1, result.size());
    }

    @Test
    void duplicateAnnualReportFactForSamePeriodKeepMostRecentlyFiled() {
        CompanyConcept.Fact original = createFactForAnnualReport(
                BEGINNING_2008, END_2008, new BigDecimal("2.18"), END_2008);

        CompanyConcept.Fact adjustedForStockSplit = createFactForAnnualReport(
                BEGINNING_2008, END_2008, new BigDecimal("2.10"), END_2009);

        Map<LocalDate, CompanyConcept.Fact> result = extractor.latestAnnualFactPerPeriod(List.of(original, adjustedForStockSplit));

        assertEquals(1, result.size());
        //Note - our map holds our end date not the filing date
        assertSame(adjustedForStockSplit, result.get(END_2008));
    }

    @Test
    void includes10KAmendments() {
        // startsWith("10-K") also matches 10-K/A, which is usually the intent
        CompanyConcept.Fact amendment = createFact(BEGINNING_2008, END_2008, BigDecimal.valueOf(2.18), ANNUAL_REPORT_AMENDMENT_FORM_IDENTIFIER, LocalDate.of(2009, 6, 1));

        Map<LocalDate, CompanyConcept.Fact> result = extractor.latestAnnualFactPerPeriod(List.of(amendment));

        assertSame(amendment, result.get(END_2008));
    }

    @Test
    void excludesQuarterlyPeriodsInsideA10K() {
        CompanyConcept.Fact quarter = new CompanyConcept.Fact(
                LocalDate.of(2008, 10, 1), END_2008, new BigDecimal("0.50"),
                ANNUAL_REPORT_FORM_IDENTIFIER, LocalDate.of(2009, 2, 26));
        Map<LocalDate, CompanyConcept.Fact> result = extractor.latestAnnualFactPerPeriod(List.of(quarter));
        assertTrue(result.isEmpty());
    }

    @Test
    void dropsFactsWithNullFields() {
        LocalDate filed = LocalDate.of(2009, 2, 26);
        CompanyConcept.Fact nullForm = new CompanyConcept.Fact(END_2008.minusDays(365), END_2008, BigDecimal.ONE, null, filed);
        CompanyConcept.Fact nullStart = new CompanyConcept.Fact(null, END_2008, BigDecimal.ONE, "10-K", filed);
        CompanyConcept.Fact nullEnd = new CompanyConcept.Fact(END_2008.minusDays(365), null, BigDecimal.ONE, "10-K", filed);
        CompanyConcept.Fact nullVal = new CompanyConcept.Fact(END_2008.minusDays(365), END_2008, null, "10-K", filed);

        Map<LocalDate, CompanyConcept.Fact> result = extractor.latestAnnualFactPerPeriod(List.of(nullForm, nullStart, nullEnd, nullVal));

        assertTrue(result.isEmpty(), "Extractor should drop bad SEC Edgar data.");
    }
}
