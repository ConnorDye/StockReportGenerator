package com.connor.stockreportgenerator.error;

import java.util.UUID;

public class ReportNotFoundException extends RuntimeException {
    public ReportNotFoundException(UUID id) {
        super("No annual report found with id " + id);
    }
}