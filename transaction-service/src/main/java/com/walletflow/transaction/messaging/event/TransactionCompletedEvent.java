package com.walletflow.transaction.messaging.event;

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
}