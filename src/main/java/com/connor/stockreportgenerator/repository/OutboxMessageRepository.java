package com.connor.stockreportgenerator.repository;

import com.connor.stockreportgenerator.model.OutboxMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OutboxMessageRepository extends JpaRepository<OutboxMessage, UUID> {

    // SKIP LOCKED lets multiple app instances run the relay without sending the same rows.
    @Query(value = """
            select * from outbox_messages
            where sent_at is null
            order by created_at
            limit :batch
            for update skip locked
            """, nativeQuery = true)
    List<OutboxMessage> lockNextBatch(@Param("batch") int batch);

    @Modifying
    @Query("update OutboxMessage o set o.sentAt = :now where o.id in :ids")
    int markSent(@Param("ids") Collection<UUID> ids, @Param("now") Instant now);

    @Modifying
    @Query("delete from OutboxMessage o where o.sentAt < :cutoff")
    int deleteSentBefore(@Param("cutoff") Instant cutoff);

    // OutboxMessageRepository
    @Query(value = "select * from outbox_messages where id = :id and sent_at is null for update skip locked",
            nativeQuery = true)
    Optional<OutboxMessage> lockUnsentById(@Param("id") UUID id);
}