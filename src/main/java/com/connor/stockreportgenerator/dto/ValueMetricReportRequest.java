package com.connor.stockreportgenerator.dto;


/**
 * CIK is the SEC unique identifier for a company. The SEC provides APIs to access financial metrics
 * given the CIK.
 * For example, <a href="https://data.sec.gov/api/xbrl/companyconcept/CIK0000064803/us-gaap/EarningsPerShareDiluted.json"/a>
 * where CVS CIK=CIK0000064803 will give you earnings per share for each period.
 * @param CIK
 */
public record ValueMetricReportRequest(String CIK) {
}
