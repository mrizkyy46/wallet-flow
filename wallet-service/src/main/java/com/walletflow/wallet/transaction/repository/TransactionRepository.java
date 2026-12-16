package com.walletflow.wallet.transaction.repository;

import com.walletflow.wallet.transaction.entity.WalletTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TransactionRepository
        extends JpaRepository<WalletTransaction, UUID> {

    Optional<WalletTransaction> findByWalletIdAndIdempotencyKey(
            UUID walletId,
            String idempotencyKey
    );
}