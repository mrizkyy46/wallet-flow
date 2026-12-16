package com.walletflow.wallet.transaction.dto;

import com.walletflow.wallet.transaction.entity.TransactionStatus;
import com.walletflow.wallet.transaction.entity.TransactionType;
import com.walletflow.wallet.transaction.entity.WalletTransaction;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TransactionResponse(
        UUID transactionId,
        UUID walletId,
        UUID destinationWalletId,
        TransactionType transactionType,
        BigDecimal amount,
        TransactionStatus status,
        String description,
        Instant createdAt
) {

    public static TransactionResponse from(
            WalletTransaction transaction
    ) {
        return new TransactionResponse(
                transaction.getId(),
                transaction.getWalletId(),
                transaction.getDestinationWalletId(),
                transaction.getTransactionType(),
                transaction.getAmount(),
                transaction.getStatus(),
                transaction.getDescription(),
                transaction.getCreatedAt()
        );
    }
}