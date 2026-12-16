package com.walletflow.wallet.account.dto;

import com.walletflow.wallet.account.entity.WalletStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record WalletResponse(
        UUID walletId,
        UUID userId,
        String fullName,
        BigDecimal balance,
        WalletStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}