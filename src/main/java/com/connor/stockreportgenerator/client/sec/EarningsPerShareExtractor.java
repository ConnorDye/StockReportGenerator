package com.connor.stockreportgenerator.client.sec;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@Slf4j
public class EarningsPerShareExtractor {

    private static final List<String> EPS_TAGS =
            List.of("EarningsPerShareDiluted", "EarningsPerShareBasicAndDiluted");

    /**
     * The map key for EPS from the report filings (see @CompanyConcept)
     */
    private static final String UNIT = "USD/shares";
    private static final int YEARS = 10;
    private static final String ANNUAL_REPORT_FILE_IDENTIFIER = "10-K";
    private static final String ANNUAL_REPORT_FILE_AMENDMENT_FORM_IDENTIFIER = "10-K/A";
    private static final Set<String> ANNUAL_REPORT_FORM_IDENTIFIERS = new HashSet<>(List.of(ANNUAL_REPORT_FILE_IDENTIFIER, ANNUAL_REPORT_FILE_AMENDMENT_FORM_IDENTIFIER));

    /**
     * Fiscal years aren't always 365 days:
     * 52/53-week fiscal years. Many companies retailers especially end their year on a particular weekday, such as the last Saturday of January. Their years are 364 days most of the time and 371 in a "53-week" year.
     * Leap years add a day.
     * Start and end dates are sometimes off by a day or two.
     */
    public static final int FISCAL_YEAR_MIN_WINDOW = 350;
    public static final int FISCAL_YEAR_MAX_WINDOW = 380;

    private final SecEdgarClient secClient;

    public BigDecimal tenYearAverage(String cik) throws IllegalStateException{
        // fiscal period end date -> annual EPS (earlier tags take priority)
        Map<LocalDate, BigDecimal> annualEps = new HashMap<>();

        for (String tag : EPS_TAGS) {
            secClient.fetchConcept(cik, "us-gaap", tag)
                    .map(c -> c.units().get(UNIT))
                    .ifPresent(facts -> latestAnnualFactPerPeriod(facts)
                            .forEach((end, fact) -> annualEps.putIfAbsent(end, fact.val())));
        }

        if (annualEps.isEmpty()) {
            throw new MetricNotFoundException("No annual EPS found for CIK " + cik);
        }

        List<BigDecimal> lastTen = annualEps.entrySet().stream()
                .sorted(Map.Entry.<LocalDate, BigDecimal>comparingByKey().reversed())
                .limit(YEARS)
                .map(Map.Entry::getValue)
                .toList();

        if (lastTen.size() < YEARS) {
            log.warn("CIK {} has only {} years of annual EPS, averaging what is available",
                    cik, lastTen.size());
        }

        return lastTen.stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(lastTen.size()), 4, RoundingMode.HALF_UP);
    }

    /**
     * The income statement in a 10-K covers three fiscal years: the current year and the two prior years.
     * The SEC API returns every fact from every filing and doesn't deduplicate.
     * This requires we account for these duplications which the .collect(...) case does below
     * =============================
     * Later filings may restate figures, or adjust per-share numbers retroactively (e.g. stock splits).
     * Keeping the most recent filing for each period gives you the most current, split-adjusted number
     * which is what you want when averaging EPS over ten years. The .collect(...(a, b) -> a.filed().isAfter(b.filed()) ? a : b)) merge function does this:
     */

     Map<LocalDate, CompanyConcept.Fact> latestAnnualFactPerPeriod(List<CompanyConcept.Fact> facts) {
        return facts.stream()
                .filter(f -> f.form() != null && ANNUAL_REPORT_FORM_IDENTIFIERS.contains(f.form()))  // filter for 10-K since SEC API also reports 10-Q
                .filter(f -> f.start() != null && f.end() != null && f.val() != null)                // filter any bad data that does not contain a start or end filing date
                .filter(f -> {
                    // 52/53-week fiscal year tolerance window
                    long days = ChronoUnit.DAYS.between(f.start(), f.end());                              // a 10-K can contain periods other than just a year
                    return days >= FISCAL_YEAR_MIN_WINDOW && days <= FISCAL_YEAR_MAX_WINDOW;              // (e.g. start=2008-10-01 and end=2008-12-31)
                })
                .collect(Collectors.toMap(
                        CompanyConcept.Fact::end,                                                        //Deduplication - turns the filtered stream of facts into a Map<LocalDate, Fact>, with one entry per fiscal period end date.
                        Function.identity(),                                                             //When two facts share the same end date, it keeps the one filed most recently.
                        (a, b) -> a.filed().isAfter(b.filed()) ? a : b));
    }
}
