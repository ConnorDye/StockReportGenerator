package com.connor.stockreportgenerator.client.sec;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
    public static final String ANNUAL_REPORT_FILE_IDENTIFIER = "10-K";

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
     * Keeps only full-year facts from 10-K filings. Each 10-K repeats prior years,
     * so the same period appears in several filings; keep the most recently filed.
     */
    private Map<LocalDate, CompanyConcept.Fact> latestAnnualFactPerPeriod(List<CompanyConcept.Fact> facts) {
        return facts.stream()
                .filter(f -> f.form() != null && f.form().startsWith(ANNUAL_REPORT_FILE_IDENTIFIER))
                .filter(f -> f.start() != null && f.end() != null && f.val() != null)
                .filter(f -> {
                    long days = ChronoUnit.DAYS.between(f.start(), f.end());
                    return days >= 350 && days <= 380; // 52/53-week years included
                })
                .collect(Collectors.toMap(
                        CompanyConcept.Fact::end,
                        Function.identity(),
                        (a, b) -> a.filed().isAfter(b.filed()) ? a : b));
    }
}
