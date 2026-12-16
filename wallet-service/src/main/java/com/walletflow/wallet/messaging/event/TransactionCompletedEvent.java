package com.walletflow.wallet.messaging.event;

import com.walletflow.wallet.transaction.entity.WalletTransaction;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TransactionCompletedEvent(
        UUID eventId,
        UUID transactionId,
        UUID walletId,
        UUID destinationWalletId,
        String transactionType,
        BigDecimal amount,
        String description,
        Instant transactionAt
) {

    public static TransactionCompletedEvent from(
            UUID eventId,
            WalletTransaction transaction
    ) {
        return new TransactionCompletedEvent(
                eventId,
                transaction.getId(),
                transaction.getWalletId(),
                transaction.getDestinationWalletId(),
                transaction.getTransactionType().name(),
                transaction.getAmount(),
                transaction.getDescription(),
                transaction.getCreatedAt()
        );
    }
}