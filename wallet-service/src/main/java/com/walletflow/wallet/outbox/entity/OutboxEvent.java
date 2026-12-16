package com.walletflow.wallet.outbox.entity;

import com.walletflow.wallet.messaging.event.TransactionCompletedEvent;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "outbox_events")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OutboxEvent {

    @Id
    private UUID id;

    @Column(name = "transaction_id", nullable = false, unique = true)
    private UUID transactionId;

    @Column(name = "event_type", nullable = false, length = 100)
    private String eventType;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private TransactionCompletedEvent payload;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OutboxStatus status;

    @Column(name = "retry_count", nullable = false)
    private int retryCount;

    @Column(name = "last_error", columnDefinition = "text")
    private String lastError;

    @Column(name = "next_retry_at", nullable = false)
    private Instant nextRetryAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    public OutboxEvent(TransactionCompletedEvent event) {
        this.id = event.eventId();
        this.transactionId = event.transactionId();
        this.eventType = "TRANSACTION_COMPLETED";
        this.payload = event;
        this.status = OutboxStatus.PENDING;
        this.retryCount = 0;
        this.nextRetryAt = Instant.now();
    }

    public void markPublished() {
        this.status = OutboxStatus.PUBLISHED;
        this.publishedAt = Instant.now();
        this.lastError = null;
    }

    public void markFailed(String error, int maxRetry) {
        this.retryCount++;
        this.lastError = error;

        if (this.retryCount >= maxRetry) {
            this.status = OutboxStatus.FAILED;
            return;
        }

        long delaySeconds = Math.min(
                300L,
                5L * (1L << Math.min(retryCount - 1, 6))
        );

        this.nextRetryAt = Instant.now()
                .plusSeconds(delaySeconds);
    }
}