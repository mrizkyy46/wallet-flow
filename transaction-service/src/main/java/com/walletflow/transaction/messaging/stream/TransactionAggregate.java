package com.walletflow.transaction.messaging.stream;

import java.math.BigDecimal;

public record TransactionAggregate(
        long totalTransactions,
        BigDecimal totalAmount
) {

    public static TransactionAggregate empty() {
        return new TransactionAggregate(
                0L,
                BigDecimal.ZERO
        );
    }

    public TransactionAggregate add(BigDecimal amount) {
        return new TransactionAggregate(
                totalTransactions + 1,
                totalAmount.add(amount)
        );
    }
}