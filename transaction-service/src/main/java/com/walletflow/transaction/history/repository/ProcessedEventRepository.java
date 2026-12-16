package com.walletflow.transaction.history.repository;

import com.walletflow.transaction.history.entity.ProcessedEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface ProcessedEventRepository
        extends JpaRepository<ProcessedEvent, UUID> {

    @Modifying
    @Query(value = """
            INSERT INTO processed_events (
                event_id,
                transaction_id,
                event_type
            )
            VALUES (
                :eventId,
                :transactionId,
                :eventType
            )
            ON CONFLICT (event_id) DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(
            @Param("eventId") UUID eventId,
            @Param("transactionId") UUID transactionId,
            @Param("eventType") String eventType
    );
}