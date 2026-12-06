package com.connor.stockreportgenerator.dto;

import java.util.List;
import java.util.UUID;

public record ValueMetricReportRequest(List<UUID> reportIdentifiers) {
}
