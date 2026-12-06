package com.connor.stockreportgenerator.model;

import com.connor.stockreportgenerator.dto.ValueMetricReportJobMessage;

import java.util.UUID;

public record ValueMetricJobCreatedEvent(OutboxMessage outbox, ValueMetricReportJobMessage message) {
}
