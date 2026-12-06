package com.connor.stockreportgenerator.model;

public enum ValueMetricReportJobStatus {
    RECEIVED,    // job was received and persisted, however not yet confirmed on the queue
    QUEUED,      // message sent to ActiveMQ
    PROCESSING,  // a consumer has claimed it
    COMPLETED,   // report is generated
    FAILED       // report generation failed
}
