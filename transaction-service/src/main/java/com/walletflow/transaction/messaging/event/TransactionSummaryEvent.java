package com.walletflow.transaction.messaging.event;

import java.math.BigDecimal;
import java.time.Instant;

public record TransactionSummaryEvent(
        String transactionType,
        Instant windowStart,
        Instant windowEnd,
        long totalTransactions,
        BigDecimal totalAmount
) {
}