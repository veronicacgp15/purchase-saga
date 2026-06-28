package com.example.saga.common.outbox;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface OutboxMessageRepository extends JpaRepository<OutboxMessage, UUID> {

    @Query("""
        select o
        from OutboxMessage o
        where o.status = :status
          and (o.nextAttemptAt is null or o.nextAttemptAt <= :now)
        order by o.createdAt asc
    """)
    List<OutboxMessage> findPending(
            @Param("status") OutboxStatus status,
            @Param("now") Instant now,
            Pageable pageable);
}
