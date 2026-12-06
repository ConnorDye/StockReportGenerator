package com.connor.stockreportgenerator.dto;

import com.connor.stockreportgenerator.model.ValueMetricReportType;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ValueMetricReportJobMessage(
        UUID jobIdentifier,
        List<UUID> annualReportIdentifiers,
        ValueMetricReportType reportType,
        String requestedBy,
        Instant submittedAt) { }
