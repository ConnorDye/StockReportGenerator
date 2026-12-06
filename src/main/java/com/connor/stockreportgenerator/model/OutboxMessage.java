package com.connor.stockreportgenerator.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Getter
@Entity
@Table(name = "outbox_messages",
        indexes = @Index(name = "idx_outbox_unsent", columnList = "sentAt, createdAt"))
public class OutboxMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID aggregateId;                 // the job id

    @Column(nullable = false)
    private String destination;               // queue name

    @Column(nullable = false, columnDefinition = "text")
    private String payload;                   // JSON of ValueMetricReportJobMessage

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant sentAt;                   // null = not yet published

    protected OutboxMessage() { }

    public OutboxMessage(UUID aggregateId, String destination, String payload) {
        this.aggregateId = aggregateId;
        this.destination = destination;
        this.payload = payload;
    }

    @PrePersist
    void onCreate() { this.createdAt = Instant.now(); }
}