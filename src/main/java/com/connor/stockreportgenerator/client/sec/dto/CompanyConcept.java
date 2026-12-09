package com.connor.stockreportgenerator.client.sec.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * CompanyConcept is a record to hold the JSON response from the SEC's Company Concept endpoint,
 * which you call with a CIK and a single XBRL tag:
 * <a href="https://data.sec.gov/api/xbrl/companyconcept/CIK0000064803/us-gaap/EarningsPerShareDiluted.json">...</a>
 * @param units
 *
 * The response maps to something like the following:
 * {
 *   "cik": 64803,
 *   "taxonomy": "us-gaap",
 *   "tag": "EarningsPerShareDiluted",
 *   "label": "Earnings Per Share, Diluted",
 *   "description": "...",
 *   "entityName": "CVS HEALTH Corp",
 *   "units": {
 *     "USD/shares": [
 *       {
 *         "start": "2022-01-01",
 *         "end": "2022-12-31",
 *         "val": 3.14,
 *         "accn": "0000064803-23-000012",
 *         "fy": 2022,
 *         "fp": "FY",
 *         "form": "10-K",
 *         "filed": "2023-02-08"
 *       },
 *       ...
 *     ]
 *   }
 * }
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CompanyConcept(Map<String, List<Fact>> units) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Fact(LocalDate start, LocalDate end, BigDecimal val,
                       String form, LocalDate filed) {}
}
