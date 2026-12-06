package com.connor.stockreportgenerator.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "annual_report_metadata")
public class AnnualReportMetadata {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String filename;

    @Column(nullable = false)
    private long sizeBytes;


    @Column(length = 100)
    private String requestedBy;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant startedAt;
    private Instant completedAt;

    @Column(length = 500)
    private String errorMessage;

    protected AnnualReportMetadata() { }   // JPA

    public AnnualReportMetadata(String filename, long sizeBytes, String requestedBy) {
        this.filename = filename;
        this.sizeBytes = sizeBytes;
        this.requestedBy = requestedBy;

    }

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getFilename() { return filename; }
    public long getSizeBytes() { return sizeBytes; }
    public String getRequestedBy() { return requestedBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getCompletedAt() { return completedAt; }
    public String getErrorMessage() { return errorMessage; }
}
