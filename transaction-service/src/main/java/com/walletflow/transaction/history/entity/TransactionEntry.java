package com.walletflow.transaction.history.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "transaction_entries")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TransactionEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "event_id", nullable = false)
    private UUID eventId;

    @Column(name = "wallet_id", nullable = false)
    private UUID walletId;

    @Column(name = "counterparty_wallet_id")
    private UUID counterpartyWalletId;

    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type", nullable = false, length = 20)
    private TransactionType transactionType;

    @Enumerated(EnumType.STRING)
    @Column(name = "entry_type", nullable = false, length = 10)
    private EntryType entryType;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(length = 255)
    private String description;

    @Column(name = "transaction_at", nullable = false)
    private Instant transactionAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public TransactionEntry(
            UUID eventId,
            UUID walletId,
            UUID counterpartyWalletId,
            TransactionType transactionType,
            EntryType entryType,
            BigDecimal amount,
            String description,
            Instant transactionAt
    ) {
        this.eventId = eventId;
        this.walletId = walletId;
        this.counterpartyWalletId = counterpartyWalletId;
        this.transactionType = transactionType;
        this.entryType = entryType;
        this.amount = amount;
        this.description = description;
        this.transactionAt = transactionAt;
    }
}