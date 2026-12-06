package com.connor.stockreportgenerator.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

/** The raw PDF bytes, keyed by the same id as {@link AnnualReportMetadata}. */
@Entity
@Table(name = "annual_report_content")
public class AnnualReportContent {

    @Id
    private UUID documentId;

    // VARBINARY -> bytea on PostgreSQL (avoids the oid/large-object mapping that @Lob produces)
    @JdbcTypeCode(SqlTypes.VARBINARY)
    @Column(nullable = false)
    private byte[] data;

    protected AnnualReportContent() { }   // JPA

    public AnnualReportContent(UUID documentId, byte[] data) {
        this.documentId = documentId;
        this.data = data;
    }

    public UUID getDocumentId() { return documentId; }
    public byte[] getData() { return data; }
}
