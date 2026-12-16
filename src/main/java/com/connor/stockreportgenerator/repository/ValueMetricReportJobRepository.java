package com.connor.stockreportgenerator.repository;

import com.connor.stockreportgenerator.model.ValueMetricReportJob;
import com.connor.stockreportgenerator.model.ValueMetricReportJobStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ValueMetricReportJobRepository extends JpaRepository<ValueMetricReportJob, UUID> {

    List<ValueMetricReportJob> findByStatusAndCreatedAtBefore(ValueMetricReportJobStatus status, Instant cutoff);

    List<ValueMetricReportJob> findByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAt(Instant from, Instant to);

    // Conditional updates keep status changes atomic, so duplicate deliveries are harmless.
    @Modifying(clearAutomatically = true)
    @Query("update ValueMetricReportJob j set j.status = ValueMetricReportJobStatus.QUEUED, " +
            "j.queuedAt = :now " +
            "where j.jobIdentifier = :id and j.status = ValueMetricReportJobStatus.RECEIVED")
    int markQueued(@Param("id") UUID id, @Param("now") Instant now);

    @Modifying(clearAutomatically = true)
    @Query("update ValueMetricReportJob j set j.status = ValueMetricReportJobStatus.PROCESSING, " +
            "j.startedAt = :now, j.attempts = j.attempts + 1, j.errorMessage = null " +
            "where j.jobIdentifier = :id " +
            "and (j.status in :allowed " +
            "     or (j.status = ValueMetricReportJobStatus.PROCESSING " +
            "         and j.startedAt < :orphanedJobIfStartedBefore " +
            "         and j.attempts < :maxAttempts))")
    int claim(@Param("id") UUID id,
              @Param("now") Instant now,
              @Param("orphanedJobIfStartedBefore") Instant orphanedJobIfStartedBefore,
              @Param("maxAttempts") int maxAttempts,
              @Param("allowed") Collection<ValueMetricReportJobStatus> allowed);

    @Modifying
    @Query("update ValueMetricReportJob j set j.status = ValueMetricReportJobStatus.QUEUED " +
            "where j.jobIdentifier = :id and j.status = ValueMetricReportJobStatus.PROCESSING")
    int releaseClaim(@Param("id") UUID id);

    /** Without a flushAutomatically = true, reports aren't saved when clearAutomatically runs
     * 1. reports.save(report)      -> INSERT queued in memory (no SQL sent)
     * 2. markCompleted() starts     -> Hibernate decides whether to flush first
     * 3. the bulk UPDATE runs       -> SQL sent: the job row changes
     * 4. clearAutomatically fires   -> persistence context emptied, queued INSERT discarded
     * 5. method returns, commit     -> only the UPDATE is committed
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update ValueMetricReportJob j set j.status = ValueMetricReportJobStatus.COMPLETED, " +
            "j.completedAt = :now where j.jobIdentifier = :id")
    int markCompleted(@Param("id") UUID id, @Param("now") Instant now);

    @Modifying(clearAutomatically = true)
    @Query("update ValueMetricReportJob j set j.status = ValueMetricReportJobStatus.FAILED, " +
            "j.errorMessage = :error where j.jobIdentifier = :id")
    int markFailed(@Param("id") UUID id, @Param("error") String error);
}
