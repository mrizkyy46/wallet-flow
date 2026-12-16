package com.walletflow.wallet.transaction.dto;

import com.walletflow.wallet.transaction.entity.TransactionType;

import java.math.BigDecimal;
import java.util.UUID;

public record TransactionCommand(
        UUID userId,
        UUID walletId,
        UUID destinationWalletId,
        TransactionType transactionType,
        BigDecimal amount,
        String description,
        String idempotencyKey
) {
}