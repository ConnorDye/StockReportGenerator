package com.connor.stockreportgenerator.dto;

import java.time.Instant;
import java.util.UUID;

public record AnnualReportResponse(UUID reportIdentifier, Instant createdAt) {
    public static AnnualReportResponse from(UUID id, Instant createdAt) {
        return new AnnualReportResponse(id, createdAt);
    }
}
