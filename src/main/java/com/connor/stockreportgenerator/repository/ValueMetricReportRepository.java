package com.connor.stockreportgenerator.repository;

import com.connor.stockreportgenerator.model.ValueMetricReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ValueMetricReportRepository extends JpaRepository<ValueMetricReport, UUID> {
    // Idempotency check used by the consumer: resolves to job.id on the entity
    boolean existsByJob_JobIdentifier(UUID jobIdentifier);

    // Optional: look up the report for a job (e.g. for a GET endpoint)
    Optional<ValueMetricReport> findByJob(UUID jobId);
}
